package com.urban.kicks.controller;

import com.urban.kicks.Modelos.*;
import com.urban.kicks.repositorios.*;
import com.urban.kicks.servicios.PedidoService;
import com.urban.kicks.servicios.ProductoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import java.io.ByteArrayOutputStream;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProductoService productoService;
    private final PedidoService pedidoService;
    private final PasswordEncoder passwordEncoder;
    private final PedidoDetalleRepository pedidoDetalleRepository;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final ProductoDetalleRepository productoDetalleRepository;
    private final InventarioRepository inventarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;

    private TallaRepository tallaRepository;
    private final ComprobantePagoRepository comprobantePagoRepository;

    @Autowired
    public AdminController(ProductoService productoService, PedidoService pedidoService,
                           PedidoDetalleRepository pedidoDetalleRepository, ProductoRepository productoRepository,
                           CategoriaRepository categoriaRepository,
                           ProductoDetalleRepository productoDetalleRepository,
                           InventarioRepository inventarioRepository) {
        this.productoService = productoService;
        this.pedidoService = pedidoService;
        this.pedidoDetalleRepository = pedidoDetalleRepository;
        this.productoRepository = productoRepository;
        this.pedidoRepository = null; // will be set via setter injection below
        this.productoDetalleRepository = productoDetalleRepository;
        this.inventarioRepository = inventarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = null; // will be set in second constructor pass
        this.passwordEncoder = null;
        this.comprobantePagoRepository = null;
    }

    @Autowired
    public void setUsuarioRepository(UsuarioRepository usuarioRepository) {
        try {
            Field f = this.getClass().getDeclaredField("usuarioRepository");
            f.setAccessible(true);
            f.set(this, usuarioRepository);
        } catch (Exception e) {
        }
    }

    @Autowired
    public void setPedidoRepository(PedidoRepository pedidoRepository) {
        try {
            Field f = this.getClass().getDeclaredField("pedidoRepository");
            f.setAccessible(true);
            f.set(this, pedidoRepository);
        } catch (Exception e) {
        }
    }

    @Autowired
    public void setTallaRepository(TallaRepository tallaRepository) {
        try {
            Field f = this.getClass().getDeclaredField("tallaRepository");
            f.setAccessible(true);
            f.set(this, tallaRepository);
        } catch (Exception e) {
        }
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        try {
            Field f = this.getClass().getDeclaredField("passwordEncoder");
            f.setAccessible(true);
            f.set(this, passwordEncoder);
        } catch (Exception e) {

        }
    }

    @Autowired
    public void setComprobantePagoRepository(ComprobantePagoRepository repo) {
        try {
            Field f = this.getClass().getDeclaredField("comprobantePagoRepository");
            f.setAccessible(true);
            f.set(this, repo);
        } catch (Exception e) {
        }
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long totalProducts = productoService.listar(null, null).size();
        long ordersToday = pedidoService.countOrdersToday();

        double totalSales = 0.0;
        try {
            if (this.pedidoRepository != null) {
                totalSales = pedidoRepository.findAll().stream()
                        .filter(p -> p != null && (p.getEstado() == null || !"CARRITO".equalsIgnoreCase(p.getEstado())))
                        .map(p -> p.getTotalPedido() != null ? p.getTotalPedido().doubleValue() : 0.0)
                        .reduce(0.0, Double::sum);
            } else {

                totalSales = pedidoService.sumSalesToday();
            }
        } catch (Exception e) {
            totalSales = 0.0;
        }
        long lowStock = 2;

        model.addAttribute("title", "Dashboard");
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("ordersToday", ordersToday);
        model.addAttribute("totalSales", totalSales);
        model.addAttribute("lowStock", lowStock);
        model.addAttribute("activePage", "dashboard");


        try {
            model.addAttribute("ventasPorCategoria", ventasPorCategoria());
        } catch (Exception ex) {
            model.addAttribute("ventasPorCategoria", java.util.Collections.emptyList());
        }
        try {
            model.addAttribute("topProductos", topProductos());
        } catch (Exception ex) {
            Map<String,Object> emptyTop = new HashMap<>();
            emptyTop.put("labels", java.util.Collections.emptyList());
            emptyTop.put("data", java.util.Collections.emptyList());
            model.addAttribute("topProductos", emptyTop);
        }

        return "admin/dashboard";
    }

    @GetMapping(value = "/api/ventas-por-categoria", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Map<String, Object>> ventasPorCategoria() {
        List<PedidoDetalle> detalles = pedidoDetalleRepository.findAll();
        Map<String, BigDecimal> sums = new LinkedHashMap<>();

        for (PedidoDetalle d : detalles) {
            if (d == null || d.getIdPedido() == null) continue;
            // ignorar items que pertenecen a carritos
            String pedidoEstado = d.getIdPedido().getEstado();
            if (pedidoEstado != null && "CARRITO".equalsIgnoreCase(pedidoEstado)) continue;

            if (d.getIdPedido().getFecha() == null) continue;

            Producto p = d.getIdProductoDetalle() != null ? d.getIdProductoDetalle().getIdProducto() : null;
            String catName = "Sin categoría";
            if (p != null && p.getCategoria() != null) {
                catName = p.getCategoria().getNombreCategoria();
            }
            BigDecimal subtotal = d.getSubtotal() != null ? d.getSubtotal() : BigDecimal.ZERO;
            sums.put(catName, sums.getOrDefault(catName, BigDecimal.ZERO).add(subtotal));
        }


        List<Map<String, Object>> result = sums.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("category", e.getKey());
                    m.put("total", e.getValue().doubleValue());
                    return m;
                })
                .sorted((a, b) -> Double.compare((Double)b.get("total"), (Double)a.get("total")))
                .collect(Collectors.toList());

        return result;
    }

    @GetMapping(value = "/api/top-productos", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> topProductos() {
        List<PedidoDetalle> detalles = pedidoDetalleRepository.findAll();
        Map<Integer, Integer> qtyByProductId = new HashMap<>();
        Map<Integer, String> nameByProductId = new HashMap<>();

        for (PedidoDetalle d : detalles) {
            if (d == null || d.getIdPedido() == null) continue;

            String pedidoEstado = d.getIdPedido().getEstado();
            if (pedidoEstado != null && "CARRITO".equalsIgnoreCase(pedidoEstado)) continue;
            if (d.getIdProductoDetalle() == null) continue;
            Producto p = d.getIdProductoDetalle().getIdProducto();
            if (p == null) continue;
            Integer pid = p.getId();
            String name = p.getNombreProducto();
            nameByProductId.put(pid, name);
            Integer cantidad = d.getCantidad() != null ? d.getCantidad() : 0;
            qtyByProductId.put(pid, qtyByProductId.getOrDefault(pid, 0) + cantidad);
        }

        List<Map.Entry<Integer, Integer>> sorted = qtyByProductId.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .limit(5)
                .collect(Collectors.toList());

        List<String> labels = new ArrayList<>();
        List<Integer> data = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : sorted) {
            labels.add(nameByProductId.getOrDefault(e.getKey(), "-"));
            data.add(e.getValue());
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("labels", labels);
        resp.put("data", data);
        return resp;
    }

    @GetMapping("/productos")
    public String productos(@RequestParam(value = "search", required = false) String search,
                             @RequestParam(value = "categoria", required = false) Integer categoriaId,
                             @RequestParam(value = "activos", required = false) Boolean activos,
                             Model model) {

        List<Categoria> categorias = categoriaRepository.findAll();

                List<Producto> productos;
                boolean hasSearch = (search != null && !search.trim().isEmpty());
                if (categoriaId != null) {
                    if (hasSearch) {
                        productos = productoRepository.findByNombreProductoContainingIgnoreCaseOrCategoria_NombreCategoriaContainingIgnoreCase(search, search);
                    } else {
                        productos = productoRepository.findByCategoria_Id(categoriaId);
                    }
                } else {
                    if (hasSearch) {
                        productos = productoRepository.findByNombreProductoContainingIgnoreCase(search);
                    } else {
                        productos = productoRepository.findAll();
                    }
                }
         if (Boolean.TRUE.equals(activos)) {
             productos = productos.stream().filter(p -> p.getEstado() != null && p.getEstado().equalsIgnoreCase("ACTIVO")).collect(Collectors.toList());
         }


        try {
            String projectDir = System.getProperty("user.dir");
            for (Producto p : productos) {
                if (p == null) continue;
                String raw = p.getUrlImg();
                if (raw == null || raw.trim().isEmpty()) { p.setUrlImg(null); continue; }
                raw = raw.trim();


                if (raw.startsWith("http://") || raw.startsWith("https://")) {

                    p.setUrlImg(raw);
                    continue;
                }


                String candidate = raw;

                if (candidate.startsWith("/")) candidate = candidate.substring(1);

                String fileName = candidate.contains("/") ? candidate.substring(candidate.lastIndexOf('/') + 1) : candidate;

                boolean found = false;
                try {
                    Path f1 = Paths.get(projectDir, "uploads", fileName);
                    if (Files.exists(f1)) {
                        p.setUrlImg("/uploads/" + fileName);
                        found = true;
                    }
                } catch (Exception ex) {  }

                if (!found) {
                    try {
                        Path f2 = Paths.get(projectDir, "src", "main", "resources", "static", "images", "uploads", fileName);
                        if (Files.exists(f2)) {
                            p.setUrlImg("/images/uploads/" + fileName);
                            found = true;
                        }
                    } catch (Exception ex) {  }
                }

                if (!found) {

                    p.setUrlImg(null);
                }
            }
        } catch (Exception ex) {

        }

        List<Talla> tallas = Collections.emptyList();
        if (this.tallaRepository != null) {
            tallas = this.tallaRepository.findAll();
        }

        model.addAttribute("categorias", categorias);
        model.addAttribute("productos", productos);
        model.addAttribute("search", search);
        model.addAttribute("categoriaSeleccionada", categoriaId);
        model.addAttribute("activos", activos != null && activos);
        model.addAttribute("tallas", tallas);
        model.addAttribute("activePage", "productos");
        return "admin/productos";
    }

    @GetMapping("/productos/editar/{id}")
    public String editarProductoGet(@PathVariable("id") Integer id, Model model) {
        Optional<Producto> pOpt = productoRepository.findById(id);
        if (pOpt.isEmpty()) {
            return "redirect:/admin/productos";
        }
        Producto editProduct = pOpt.get();
        List<Categoria> categorias = categoriaRepository.findAll();

        List<Producto> productos = productoRepository.findAll();
        List<Talla> tallas = Collections.emptyList();
        if (this.tallaRepository != null) tallas = this.tallaRepository.findAll();

        model.addAttribute("categorias", categorias);
        model.addAttribute("productos", productos);
        model.addAttribute("tallas", tallas);
        model.addAttribute("activePage", "productos");
        model.addAttribute("editProduct", editProduct);
        return "admin/productos";
    }

    @PostMapping("/productos/{id}/editar")
    public String editarProductoPost(@PathVariable("id") Integer id,
                                     @RequestParam("nombre") String nombre,
                                     @RequestParam(value = "marca", required = false) String marca,
                                     @RequestParam(value = "modelo", required = false) String modeloParam,
                                     @RequestParam(value = "descripcion", required = false) String descripcion,
                                     @RequestParam(value = "paisOrigen", required = false) String paisOrigen,
                                     @RequestParam(value = "precio", required = false) String precioStr,
                                     @RequestParam(value = "categoriaId", required = false) Integer categoriaId,
                                     @RequestParam(value = "estado", required = false) String estado,
                                     @RequestParam(value = "urlImg", required = false) String urlImg,
                                     @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {
        Optional<Producto> pOpt = productoRepository.findById(id);
        if (pOpt.isPresent()) {
            Producto p = pOpt.get();
            p.setNombreProducto(nombre != null ? nombre.trim() : p.getNombreProducto());
            p.setMarca(marca != null ? marca.trim() : p.getMarca());
            p.setModeloProducto(modeloParam != null ? modeloParam.trim() : p.getModeloProducto());
            p.setDescripcion(descripcion != null ? descripcion.trim() : p.getDescripcion());
            p.setPaisOrigen(paisOrigen != null ? paisOrigen.trim() : p.getPaisOrigen());
            if (precioStr != null && !precioStr.trim().isEmpty()) {
                try { p.setPrecio(new BigDecimal(precioStr.trim())); } catch (Exception e) { }
            }
            p.setEstado(estado != null && !estado.isEmpty() ? estado : p.getEstado());
            p.setUrlImg(urlImg != null && !urlImg.trim().isEmpty() ? urlImg.trim() : p.getUrlImg());

            if (imageFile != null && !imageFile.isEmpty()) {
                String stored = storeImage(imageFile);
                if (stored != null) p.setUrlImg(stored);
            }
            if (categoriaId != null) {
                Optional<Categoria> cOpt = categoriaRepository.findById(categoriaId);
                cOpt.ifPresent(p::setCategoria);
            }
            productoRepository.save(p);
        }
        return "redirect:/admin/productos";
    }

    @PostMapping("/productos/{id}/detalles")
    public String crearProductoDetalle(@PathVariable("id") Integer id,
                                       @RequestParam(value = "tallaId", required = false) Integer tallaId,
                                       @RequestParam(value = "color", required = false) String color,
                                       @RequestParam(value = "genero", required = false) String genero) {
        Optional<Producto> pOpt = productoRepository.findById(id);
        if (pOpt.isEmpty()) return "redirect:/admin/productos";
        ProductoDetalle pd = new ProductoDetalle();
        pd.setIdProducto(pOpt.get());
        if (tallaId != null && this.tallaRepository != null) {
            Optional<Talla> tOpt = this.tallaRepository.findById(tallaId);
            tOpt.ifPresent(pd::setIdTalla);
        }
        pd.setColor(color != null ? color.trim() : "");
        pd.setGenero(genero != null ? genero : "U");
        productoDetalleRepository.save(pd);
        return "redirect:/admin/productos";
    }


    @PostMapping("/productos")
    public String crearProducto(@RequestParam("nombre") String nombre,
                                @RequestParam(value = "marca", required = false) String marca,
                                @RequestParam(value = "modelo", required = false) String modelo,
                                @RequestParam(value = "descripcion", required = false) String descripcion,
                                @RequestParam(value = "paisOrigen", required = false) String paisOrigen,
                                @RequestParam(value = "precio", required = false) String precioStr,
                                @RequestParam(value = "categoriaId", required = false) Integer categoriaId,
                                @RequestParam(value = "estado", required = false) String estado,
                                @RequestParam(value = "urlImg", required = false) String urlImg,
                                @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {

        try {
            System.out.println("[AdminController.crearProducto] recibidos: nombre='" + nombre + "', marca='" + marca + "', modelo='" + modelo + "', precio='" + precioStr + "', categoriaId='" + categoriaId + "', estado='" + estado + "'");

            if (nombre == null || nombre.trim().isEmpty()) {
                System.out.println("[AdminController.crearProducto] error: nombre vacío");
                return "redirect:/admin/productos";
            }

            Producto p = new Producto();
            p.setNombreProducto(nombre != null ? nombre.trim() : "");
            p.setMarca(marca != null ? marca.trim() : null);
            p.setModeloProducto(modelo != null ? modelo.trim() : null);
            p.setDescripcion(descripcion != null ? descripcion.trim() : null);
            p.setPaisOrigen(paisOrigen != null ? paisOrigen.trim() : null);
            if (precioStr != null && !precioStr.trim().isEmpty()) {
                try {
                    p.setPrecio(new BigDecimal(precioStr.trim()));
                } catch (Exception e) {
                    p.setPrecio(java.math.BigDecimal.ZERO);
                }
            } else {
                p.setPrecio(java.math.BigDecimal.ZERO);
            }
            p.setEstado(estado != null && !estado.isEmpty() ? estado : "ACTIVO");
            p.setUrlImg(urlImg != null && !urlImg.trim().isEmpty() ? urlImg.trim() : null);
            if (imageFile != null && !imageFile.isEmpty()) {
                String stored = storeImage(imageFile);
                if (stored != null) p.setUrlImg(stored);
            }
            if (categoriaId != null) {
                Optional<Categoria> cOpt = categoriaRepository.findById(categoriaId);
                cOpt.ifPresent(p::setCategoria);
            }

            if (this.productoRepository == null) {
                System.out.println("[AdminController.crearProducto] productoRepository es null, no se puede guardar");
                return "redirect:/admin/productos";
            }

            Producto saved = productoRepository.save(p);
            System.out.println("[AdminController.crearProducto] producto guardado id=" + (saved != null ? saved.getId() : "null"));
        } catch (Exception ex) {

            ex.printStackTrace();

            return "redirect:/admin/productos";
        }
        return "redirect:/admin/productos";
    }

    @GetMapping("/inventario")
    public String inventario(@RequestParam(value = "search", required = false) String search, Model model) {

        List<ProductoDetalle> pds = productoDetalleRepository.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (ProductoDetalle pd : pds) {
            Map<String, Object> m = new HashMap<>();
            Producto p = pd != null ? pd.getIdProducto() : null;
            String nombre = p != null ? p.getNombreProducto() : "-";
            if (search != null && !search.isEmpty() && !nombre.toLowerCase().contains(search.toLowerCase())) continue;

            Optional<Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(pd.getId());
            if (invOpt.isPresent()) {
                Inventario inv = invOpt.get();
                m.put("id", inv.getId());
                m.put("productoDetalleId", pd.getId());
                m.put("sku", inv.getSku());
                m.put("descripcion", inv.getDescripcion());
                m.put("stockMinimo", inv.getStockMinimo());
                m.put("stock", inv.getStock() != null ? inv.getStock() : 0);
            } else {
                m.put("id", null);
                m.put("productoDetalleId", pd.getId());
                m.put("sku", "");
                m.put("descripcion", "");
                m.put("stockMinimo", 0);
                m.put("stock", 0);
            }
            m.put("nombre", nombre);
            m.put("modelo", p != null ? p.getModeloProducto() : "-");
            m.put("talla", pd.getIdTalla() != null ? pd.getIdTalla().getDescripcion() : "-");
            m.put("color", pd.getColor() != null ? pd.getColor() : "-");

            out.add(m);
        }


        List<Map<String,Object>> productoDetalles = new ArrayList<>();
        for (ProductoDetalle pd : pds) {
            Map<String,Object> mm = new HashMap<>();
            mm.put("id", pd.getId());
            Producto p = pd.getIdProducto();
            String label = (p != null ? p.getNombreProducto() : "-") + " - " + (pd.getColor() != null ? pd.getColor() : "-") + " - " + (pd.getIdTalla()!=null?pd.getIdTalla().getDescripcion():"-");
            mm.put("label", label);
            productoDetalles.add(mm);
        }


        List<Inventario> invs = inventarioRepository.findAll();
        Map<String, Integer> sums = new LinkedHashMap<>();
        for (Inventario inv : invs) {
            ProductoDetalle pd = inv.getIdProductoDetalle();
            Producto p = pd != null ? pd.getIdProducto() : null;
            String modelo = p != null && p.getModeloProducto() != null ? p.getModeloProducto() : "Sin modelo";
            Integer s = inv.getStock() != null ? inv.getStock() : 0;
            sums.put(modelo, sums.getOrDefault(modelo, 0) + s);
        }
        List<String> labels = new ArrayList<>();
        List<Integer> data = new ArrayList<>();
        sums.forEach((k,v) -> { labels.add(k); data.add(v); });

        model.addAttribute("inventarioItems", out);
        model.addAttribute("stockModelLabels", labels);
        model.addAttribute("stockModelData", data);
        model.addAttribute("inventoryCount", out.size());
        model.addAttribute("productoDetalles", productoDetalles);
        model.addAttribute("search", search);
        model.addAttribute("activePage", "inventario");
        return "admin/inventario";
    }

    @GetMapping(value = "/api/inventario", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Map<String, Object>> apiInventario(@RequestParam(value = "search", required = false) String search) {
        List<Inventario> invs = inventarioRepository.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Inventario inv : invs) {
            Map<String, Object> m = new HashMap<>();
            ProductoDetalle pd = inv.getIdProductoDetalle();
            Producto p = pd != null ? pd.getIdProducto() : null;
            String nombre = p != null ? p.getNombreProducto() : "-";
            if (search != null && !search.isEmpty() && !nombre.toLowerCase().contains(search.toLowerCase())) continue;
            m.put("id", inv.getId());
            m.put("nombre", nombre);
            m.put("sku", inv.getSku());
            m.put("descripcion", inv.getDescripcion());
            m.put("modelo", p != null ? p.getModeloProducto() : "-");
            m.put("talla", pd != null && pd.getIdTalla() != null ? pd.getIdTalla().getDescripcion() : "-");
            m.put("color", pd != null ? pd.getColor() : "-");
            m.put("stock", inv.getStock() != null ? inv.getStock() : 0);
            out.add(m);
        }
        return out;
    }

    @GetMapping(value = "/api/stock-por-modelo", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Map<String, Object>> stockPorModelo() {
        List<Inventario> invs = inventarioRepository.findAll();
        Map<String, Integer> sums = new HashMap<>();
        for (Inventario inv : invs) {
            ProductoDetalle pd = inv.getIdProductoDetalle();
            Producto p = pd != null ? pd.getIdProducto() : null;
            String modelo = p != null && p.getModeloProducto() != null ? p.getModeloProducto() : "Sin modelo";
            Integer s = inv.getStock() != null ? inv.getStock() : 0;
            sums.put(modelo, sums.getOrDefault(modelo, 0) + s);
        }
        List<Map<String, Object>> out = sums.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("modelo", e.getKey());
                    m.put("total", e.getValue());
                    return m;
                })
                .sorted((a, b) -> Integer.compare((Integer)b.get("total"), (Integer)a.get("total")))
                .collect(Collectors.toList());

        return out;
    }

    @GetMapping("/categorias")
    public String categorias(Model model) {
        // pasar lista de categorías al modelo para que la vista las muestre
        List<Categoria> categorias = categoriaRepository.findAll();
        model.addAttribute("categorias", categorias);
        model.addAttribute("activePage", "categorias");
        return "admin/categorias";
    }

    @PostMapping("/categorias")
    public String crearCategoriaFromForm(@RequestParam("nombre") String nombre,
                                          @RequestParam(value = "descripcion", required = false) String descripcion) {
        if (nombre != null && !nombre.trim().isEmpty()) {
            Categoria c = new Categoria();
            c.setNombreCategoria(nombre.trim());
            c.setDescripcion(descripcion != null ? descripcion.trim() : "");
            c.setEstado("ACTIVO");
            categoriaRepository.save(c);
        }
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/editar")
    public String editarCategoria(@PathVariable("id") Integer id,
                                  @RequestParam("nombre") String nombre,
                                  @RequestParam(value = "descripcion", required = false) String descripcion,
                                  @RequestParam(value = "estado", required = false) String estado) {
        Optional<Categoria> opt = categoriaRepository.findById(id);
        if (opt.isPresent()) {
            Categoria c = opt.get();
            if (nombre != null && !nombre.trim().isEmpty()) c.setNombreCategoria(nombre.trim());
            c.setDescripcion(descripcion != null ? descripcion.trim() : "");
            c.setEstado(estado != null ? estado : c.getEstado());
            categoriaRepository.save(c);
        }
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/eliminar")
    public String eliminarCategoria(@PathVariable("id") Integer id) {
        try {
            categoriaRepository.deleteById(id);
        } catch (Exception e) {

        }
        return "redirect:/admin/categorias";
    }

    @GetMapping(value = "/api/categorias", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Map<String, Object>> apiCategorias() {
        List<Categoria> cats = categoriaRepository.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Categoria c : cats) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getId());
            m.put("nombre", c.getNombreCategoria());
            m.put("descripcion", c.getDescripcion());
            m.put("estado", c.getEstado());
            out.add(m);
        }
        return out;
    }

    @PostMapping(value = "/api/categorias", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> apiCrearCategoria(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> body) {
        String nombre = body.getOrDefault("nombre", "").toString();
        String descripcion = body.getOrDefault("descripcion", "").toString();
        Categoria c = new Categoria();
        c.setNombreCategoria(nombre);
        c.setDescripcion(descripcion);
        c.setEstado("ACTIVO");
        Categoria saved = categoriaRepository.save(c);
        Map<String, Object> resp = new HashMap<>();
        resp.put("id", saved.getId());
        resp.put("nombre", saved.getNombreCategoria());
        resp.put("descripcion", saved.getDescripcion());
       resp.put("estado", saved.getEstado());
        return resp;
    }

    @GetMapping("/ventas")
    public String ventas(@RequestParam(value = "search", required = false) String search, Model model) {
        // listar pedidos filtrando por cliente
        List<Pedido> pedidos = Collections.emptyList();
        if (this.pedidoRepository != null) pedidos = this.pedidoRepository.findAll();
        List<Map<String,Object>> out = new ArrayList<>();
        for (Pedido p : pedidos) {
            Map<String,Object> m = new HashMap<>();
            String cliente = "-";
            if (p.getIdUsuario() != null) {
                Usuario u = p.getIdUsuario();
                cliente = ((u.getNombre()!=null?u.getNombre():"") + " " + (u.getApellido()!=null?u.getApellido():"" )).trim();
            }
            if (search != null && !search.isEmpty() && (cliente == null || !cliente.toLowerCase().contains(search.toLowerCase()))) continue;
            m.put("id", p.getId());
            m.put("cliente", cliente);
            m.put("usuario", p.getIdUsuario());
            m.put("fecha", p.getFecha());
            m.put("total", p.getTotalPedido() != null ? p.getTotalPedido().doubleValue() : 0.0);
            m.put("estado", p.getEstado());
            out.add(m);
        }
        // usuarios para el select
        List<Usuario> usuarios = Collections.emptyList();
        if (this.usuarioRepository != null) usuarios = this.usuarioRepository.findAll();

        // productos y variantes para los selects del modal
        List<Producto> productos = Collections.emptyList();
        List<ProductoDetalle> productoDetalles = Collections.emptyList();
        try {
            if (this.productoRepository != null) productos = this.productoRepository.findAll();
        } catch (Exception ex) { productos = Collections.emptyList(); }
        try {
            if (this.productoDetalleRepository != null) productoDetalles = this.productoDetalleRepository.findAll();
        } catch (Exception ex) { productoDetalles = Collections.emptyList(); }

        model.addAttribute("ventas", out);
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("productos", productos);
        model.addAttribute("productoDetalles", productoDetalles);
        model.addAttribute("search", search);
        model.addAttribute("activePage", "ventas");
        return "admin/ventas";
    }

    @PostMapping("/ventas")
    public String crearVenta(@RequestParam(value = "usuarioId", required = false) Integer usuarioId,
                             @RequestParam(value = "total", required = false) String totalStr,
                             @RequestParam(value = "direccion", required = false) String direccion,
                             @RequestParam(value = "celularContacto", required = false) String celularContacto,
                             @RequestParam(value = "metodoPago", required = false) String metodoPago,
                             @RequestParam(value = "numeroComprobante", required = false) String numeroComprobante,
                             @RequestParam(value = "codigoPago", required = false) String codigoPago,
                             @RequestParam(value = "nombrePago", required = false) String nombrePago,
                             @RequestParam(value = "dniPago", required = false) String dniPago,
                             @RequestParam(value = "observaciones", required = false) String observaciones,
                             @RequestParam(value = "action", required = false) String action,
                             // nuevos arrays para líneas de venta
                             @RequestParam(value = "productoDetalleId", required = false) List<Integer> productoDetalleIds,
                             @RequestParam(value = "cantidad", required = false) List<Integer> cantidades,
                             @RequestParam(value = "precioUnitario", required = false) List<String> preciosUnitarios) {
         if (this.pedidoRepository == null) return "redirect:/admin/ventas";
         try {
             Pedido pedido = new Pedido();
             if (usuarioId != null && this.usuarioRepository != null) {
                 Optional<Usuario> uOpt = this.usuarioRepository.findById(usuarioId);
                 uOpt.ifPresent(pedido::setIdUsuario);
             }
             pedido.setFecha(Instant.now());
             try {
                BigDecimal total = (totalStr != null && !totalStr.trim().isEmpty()) ? new BigDecimal(totalStr.trim()) : BigDecimal.ZERO;
                pedido.setTotalPedido(total);
             } catch (Exception e) {
                pedido.setTotalPedido(BigDecimal.ZERO);
             }
             pedido.setEstado("PENDIENTE");
             pedido.setDireccionEnvio(direccion != null ? direccion.trim() : null);
             pedido.setCelularContacto(celularContacto != null ? celularContacto.trim() : null);
             Pedido saved = this.pedidoRepository.save(pedido);

            // Procesar líneas de venta si existen
            if (productoDetalleIds != null && !productoDetalleIds.isEmpty()) {
                for (int i = 0; i < productoDetalleIds.size(); i++) {
                    Integer pdId = productoDetalleIds.get(i);
                    Integer qty = (cantidades != null && cantidades.size() > i) ? cantidades.get(i) : 1;
                    String priceStr = (preciosUnitarios != null && preciosUnitarios.size() > i) ? preciosUnitarios.get(i) : "0";
                    BigDecimal unitPrice = BigDecimal.ZERO;
                    try { unitPrice = new BigDecimal(priceStr); } catch (Exception ex) { unitPrice = BigDecimal.ZERO; }
                    if (pdId == null || qty == null || qty <= 0) continue;

                    Optional<ProductoDetalle> pdOpt = productoDetalleRepository.findById(pdId);
                    if (pdOpt.isEmpty()) continue;
                    ProductoDetalle pd = pdOpt.get();

                    PedidoDetalle det = new PedidoDetalle();
                    det.setIdPedido(saved);
                    det.setIdProductoDetalle(pd);
                    det.setCantidad(qty);
                    det.setPrecioUnitario(unitPrice);
                    det.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(qty)));
                    pedidoDetalleRepository.save(det);

                    // Reducir stock si hay inventario asociado
                    try {
                        Optional<Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(pd.getId());
                        if (invOpt.isPresent()) {
                            Inventario inv = invOpt.get();
                            Integer current = inv.getStock() != null ? inv.getStock() : 0;
                            int newStock = Math.max(0, current - qty);
                            inv.setStock(newStock);
                            inventarioRepository.save(inv);
                        }
                    } catch (Exception ex) {
                        System.out.println("[crearVenta] error actualizando inventario para pdId=" + pdId + ": " + ex.getMessage());
                    }
                }

                // Recalcular total en base a las líneas si no fue proporcionado
                try {
                    BigDecimal recomputed = pedidoDetalleRepository.findAll().stream()
                            .filter(d -> d.getIdPedido() != null && d.getIdPedido().getId().equals(saved.getId()))
                            .map(d -> d.getSubtotal() != null ? d.getSubtotal() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    saved.setTotalPedido(recomputed);
                    pedidoRepository.save(saved);
                } catch (Exception ex) {
                    System.out.println("[crearVenta] error recalculando total: " + ex.getMessage());
                }
            }

             boolean tienePago = (metodoPago != null && !metodoPago.trim().isEmpty()) || (numeroComprobante != null && !numeroComprobante.trim().isEmpty()) || (codigoPago != null && !codigoPago.trim().isEmpty());
             if (tienePago && this.comprobantePagoRepository != null) {
                 ComprobantePago cp = new ComprobantePago();
                 cp.setIdPedido(saved);
                 cp.setIdUsuario(saved.getIdUsuario() != null ? saved.getIdUsuario() : null);
                 cp.setMetodoPago(metodoPago != null ? metodoPago.trim() : "");
                 cp.setNumeroComprobante(numeroComprobante != null ? numeroComprobante.trim() : "");
                 cp.setCodigoPago(codigoPago != null ? codigoPago.trim() : "");
                 cp.setNombrePago(nombrePago != null ? nombrePago.trim() : "");
                 cp.setDniPago(dniPago != null ? dniPago.trim() : "");
                 cp.setObservaciones(observaciones != null ? observaciones.trim() : "");
                 cp.setMontoTotal(saved.getTotalPedido() != null ? saved.getTotalPedido() : java.math.BigDecimal.ZERO);
                 cp.setEstado("CONFIRMADO");
                 cp.setTipoComprobante("BOLETA");
                 cp.setNombrePago(cp.getNombrePago() != null && !cp.getNombrePago().isEmpty() ? cp.getNombrePago() : (saved.getIdUsuario()!=null? (saved.getIdUsuario().getNombre()!=null?saved.getIdUsuario().getNombre():"") : ""));
                 this.comprobantePagoRepository.save(cp);
             }

             if ("create_download".equals(action)) {
                 return "redirect:/admin/ventas/" + saved.getId() + "/pdf";
             }
         } catch (Exception ex) {

         }
         return "redirect:/admin/ventas";
     }

    @GetMapping("/ventas/{id}/pdf")
    public ResponseEntity<byte[]> descargarPdf(@PathVariable("id") Integer id) {
        if (this.pedidoRepository == null) return ResponseEntity.notFound().build();
        Optional<Pedido> pOpt = this.pedidoRepository.findById(id);
        if (pOpt.isEmpty()) return ResponseEntity.notFound().build();
        Pedido p = pOpt.get();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 16);
                cs.newLineAtOffset(50, 750);
                cs.showText("Comprobante de Venta - ID " + (p.getId() != null ? p.getId() : "-"));
                cs.endText();

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 12);
                cs.newLineAtOffset(50, 720);
                String cliente = "-";
                if (p.getIdUsuario() != null) {
                    Usuario u = p.getIdUsuario();
                    cliente = ((u.getNombre()!=null?u.getNombre():"") + " " + (u.getApellido()!=null?u.getApellido():"")).trim();
                }
                cs.showText("Cliente: " + cliente);
                cs.endText();

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Fecha: " + (p.getFecha() != null ? p.getFecha().toString() : "-"));
                cs.endText();

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 12);
                cs.newLineAtOffset(50, 680);
                cs.showText("Total: S/. " + (p.getTotalPedido() != null ? p.getTotalPedido().toString() : "0.00"));
                cs.endText();

                Optional<ComprobantePago> cpOpt = comprobantePagoRepository.findByIdPedido_Id(p.getId());
                if (cpOpt.isPresent()) {
                    ComprobantePago cp = cpOpt.get();
                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(50, 650);
                    cs.showText("Método de Pago: " + (cp.getMetodoPago() != null ? cp.getMetodoPago() : "-"));
                    cs.endText();

                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(50, 630);
                    cs.showText("Número de Comprobante: " + (cp.getNumeroComprobante() != null ? cp.getNumeroComprobante() : "-"));
                    cs.endText();

                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(50, 610);
                    cs.showText("Código de Pago: " + (cp.getCodigoPago() != null ? cp.getCodigoPago() : "-"));
                    cs.endText();

                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(50, 590);
                    cs.showText("Nombre del Pagador: " + (cp.getNombrePago() != null ? cp.getNombrePago() : "-"));
                    cs.endText();

                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(50, 570);
                    cs.showText("DNI del Pagador: " + (cp.getDniPago() != null ? cp.getDniPago() : "-"));
                    cs.endText();

                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(50, 550);
                    cs.showText("Observaciones: " + (cp.getObservaciones() != null ? cp.getObservaciones() : "-"));
                    cs.endText();
                }
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            byte[] data = baos.toByteArray();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "comprobante-" + id + ".pdf");
            return ResponseEntity.ok().headers(headers).body(data);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/usuarios")
    public String usuariosAdmin(Model model) {
        List<Usuario> usuarios = Collections.emptyList();
        if (this.usuarioRepository != null) {
            try {
                usuarios = this.usuarioRepository.findAll().stream()
                        .filter(u -> u != null && u.getRol() != null && "CLIENTE".equalsIgnoreCase(u.getRol()))
                        .collect(java.util.stream.Collectors.toList());
            } catch (Exception ex) {
                usuarios = Collections.emptyList();
            }
        }
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("activePage", "usuarios");
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/editar")
    public String editarUsuario(@PathVariable("id") Integer id,
                                @RequestParam(value = "nombre", required = false) String nombre,
                                @RequestParam(value = "apellido", required = false) String apellido,
                                @RequestParam(value = "correo", required = false) String correo,
                                @RequestParam(value = "celular", required = false) String celular,
                                @RequestParam(value = "rol", required = false) String rol,
                                @RequestParam(value = "estado", required = false) String estado) {
        if (this.usuarioRepository == null || id == null) return "redirect:/admin/usuarios";
        try {
            Optional<Usuario> uOpt = this.usuarioRepository.findById(id);
            if (uOpt.isPresent()) {
                Usuario u = uOpt.get();
                if (nombre != null) u.setNombre(nombre.trim());
                if (apellido != null) u.setApellido(apellido.trim());
                if (correo != null) u.setCorreo(correo.trim());
                if (celular != null) u.setCelular(celular.trim());
                if (rol != null) u.setRol(rol.trim());
                if (estado != null) u.setEstado(estado.trim());
                this.usuarioRepository.save(u);
            }
        } catch (Exception ex) {
            System.out.println("[editarUsuario] error: " + ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/cambiar-password")
    public String cambiarPassword(@PathVariable("id") Integer id,
                                  @RequestParam(value = "password", required = false) String password,
                                  @RequestParam(value = "confirmPassword", required = false) String confirmPassword) {
        if (this.usuarioRepository == null || id == null) return "redirect:/admin/usuarios";
        try {
            if (password == null || password.isEmpty() || confirmPassword == null || !password.equals(confirmPassword)) {
                // password inválida o no coincide
                return "redirect:/admin/usuarios?error=pass";
            }
            Optional<Usuario> uOpt = this.usuarioRepository.findById(id);
            if (uOpt.isPresent()) {
                Usuario u = uOpt.get();
                if (this.passwordEncoder != null) {
                    u.setPassword(this.passwordEncoder.encode(password));
                } else {
                    u.setPassword(password); // fallback (no recomendado)
                }
                this.usuarioRepository.save(u);
            }
        } catch (Exception ex) {
            System.out.println("[cambiarPassword] error: " + ex.getMessage());
            return "redirect:/admin/usuarios?error=save";
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/usuarios/{id}/cambiar-password")
    public String cambiarPasswordGet(@PathVariable("id") Integer id) {
        // Evitar 404 si el usuario abre la URL por GET; redirigimos a la lista de usuarios
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/eliminar")
    public String eliminarUsuario(@PathVariable("id") Integer id) {
        if (this.usuarioRepository == null || id == null) return "redirect:/admin/usuarios";
        try {
            this.usuarioRepository.deleteById(id);
        } catch (Exception ex) {
            System.out.println("[eliminarUsuario] error: " + ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/reportes")
    public String reportes(@RequestParam(value = "year", required = false) Integer year,
                           @RequestParam(value = "month", required = false) Integer month,
                           Model model) {
        java.time.LocalDate now = java.time.LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();

        model.addAttribute("title", "Reportes estratégicos");
        model.addAttribute("activePage", "reportes");
        model.addAttribute("selectedYear", y);
        model.addAttribute("selectedMonth", m);

        try { model.addAttribute("resumen", reporteResumen(y, m)); } catch (Exception ex) { model.addAttribute("resumen", java.util.Collections.emptyMap()); }
        try { model.addAttribute("ventasPorMarca", ventasPorMarca(y, m)); } catch (Exception ex) { model.addAttribute("ventasPorMarca", java.util.Collections.emptyList()); }
        try { model.addAttribute("tallasTop", tallasTop(y, m)); } catch (Exception ex) { model.addAttribute("tallasTop", java.util.Collections.emptyList()); }
        try { model.addAttribute("ingresosMensuales", ingresosMensuales(y)); } catch (Exception ex) { model.addAttribute("ingresosMensuales", java.util.Collections.emptyList()); }

        return "admin/reportes";
    }

    // Helper: resumen de reportes para un mes/año
    public Map<String, Object> reporteResumen(int year, int month) {
        Map<String, Object> out = new HashMap<>();
        List<Pedido> pedidos = this.pedidoRepository != null ? this.pedidoRepository.findAll() : Collections.emptyList();
        double totalSales = 0.0;
        int transactions = 0;
        int productsSold = 0;
        for (Pedido p : pedidos) {
            if (p == null || p.getFecha() == null) continue;
            if (p.getEstado() != null && "CARRITO".equalsIgnoreCase(p.getEstado())) continue;
            ZonedDateTime z = p.getFecha().atZone(ZoneId.systemDefault());
            if (z.getYear() == year && z.getMonthValue() == month) {
                transactions++;
                totalSales += p.getTotalPedido() != null ? p.getTotalPedido().doubleValue() : 0.0;
            }
        }
        List<PedidoDetalle> detalles = pedidoDetalleRepository.findAll();
        for (PedidoDetalle d : detalles) {
            if (d == null || d.getIdPedido() == null || d.getIdPedido().getFecha() == null) continue;
            if (d.getIdPedido().getEstado() != null && "CARRITO".equalsIgnoreCase(d.getIdPedido().getEstado())) continue;
            ZonedDateTime z = d.getIdPedido().getFecha().atZone(ZoneId.systemDefault());
            if (z.getYear() == year && z.getMonthValue() == month) {
                productsSold += d.getCantidad() != null ? d.getCantidad() : 0;
            }
        }
        out.put("totalSales", totalSales);
        out.put("transactions", transactions);
        out.put("productsSold", productsSold);
        return out;
    }

    // ventas por marca
    public List<Map<String,Object>> ventasPorMarca(int year, int month) {
        Map<String, Double> sums = new HashMap<>();
        List<PedidoDetalle> detalles = pedidoDetalleRepository.findAll();
        for (PedidoDetalle d : detalles) {
            if (d == null || d.getIdPedido() == null || d.getIdPedido().getFecha() == null) continue;
            if (d.getIdPedido().getEstado() != null && "CARRITO".equalsIgnoreCase(d.getIdPedido().getEstado())) continue;
            ZonedDateTime z = d.getIdPedido().getFecha().atZone(ZoneId.systemDefault());
            if (z.getYear() == year && z.getMonthValue() == month) {
                Producto p = d.getIdProductoDetalle() != null ? d.getIdProductoDetalle().getIdProducto() : null;
                String marca = (p != null && p.getMarca() != null) ? p.getMarca() : "Sin marca";
                double sub = d.getSubtotal() != null ? d.getSubtotal().doubleValue() : 0.0;
                sums.put(marca, sums.getOrDefault(marca, 0.0) + sub);
            }
        }
        return sums.entrySet().stream().map(e -> { Map<String,Object> m = new HashMap<>(); m.put("marca", e.getKey()); m.put("total", e.getValue()); return m; }).sorted((a,b)->Double.compare((Double)b.get("total"),(Double)a.get("total"))).collect(Collectors.toList());
    }

    // tallas top
    public List<Map<String,Object>> tallasTop(int year, int month) {
        Map<String, Integer> counts = new HashMap<>();
        List<PedidoDetalle> detalles = pedidoDetalleRepository.findAll();
        for (PedidoDetalle d : detalles) {
            if (d == null || d.getIdPedido() == null || d.getIdPedido().getFecha() == null) continue;
            if (d.getIdPedido().getEstado() != null && "CARRITO".equalsIgnoreCase(d.getIdPedido().getEstado())) continue;
            ZonedDateTime z = d.getIdPedido().getFecha().atZone(ZoneId.systemDefault());
            if (z.getYear() == year && z.getMonthValue() == month) {
                String talla = (d.getIdProductoDetalle() != null && d.getIdProductoDetalle().getIdTalla() != null) ? d.getIdProductoDetalle().getIdTalla().getDescripcion() : "-";
                counts.put(talla, counts.getOrDefault(talla, 0) + (d.getCantidad()!=null?d.getCantidad():0));
            }
        }
        return counts.entrySet().stream().map(e->{ Map<String,Object> m = new HashMap<>(); m.put("talla", e.getKey()); m.put("cantidad", e.getValue()); return m; }).sorted((a,b)->Integer.compare((Integer)b.get("cantidad"),(Integer)a.get("cantidad"))).limit(10).collect(Collectors.toList());
    }

    // ingresos mensuales
    public List<Map<String,Object>> ingresosMensuales(int year) {
        double[] meses = new double[12];
        List<Pedido> pedidos = this.pedidoRepository != null ? this.pedidoRepository.findAll() : Collections.emptyList();
        for (Pedido p : pedidos) {
            if (p == null || p.getFecha() == null) continue;
            if (p.getEstado() != null && "CARRITO".equalsIgnoreCase(p.getEstado())) continue;
            ZonedDateTime z = p.getFecha().atZone(ZoneId.systemDefault());
            if (z.getYear() == year) {
                meses[z.getMonthValue()-1] += p.getTotalPedido() != null ? p.getTotalPedido().doubleValue() : 0.0;
            }
        }
        List<Map<String,Object>> out = new ArrayList<>();
        for (int i=0;i<12;i++){ Map<String,Object> m = new HashMap<>(); m.put("month", i+1); m.put("total", meses[i]); out.add(m); }
        return out;
    }

    private String storeImage(MultipartFile file) {
        try {
            String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
            // Sanitize filename: keep only basic chars
            String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
            String fileName = System.currentTimeMillis() + "-" + safeName;

            // Guardar siempre en la carpeta 'uploads' en el filesystem del proyecto
            String projectDir = System.getProperty("user.dir");
            Path uploadDir = Paths.get(projectDir, "uploads");
            Files.createDirectories(uploadDir);
            Path targetPath = uploadDir.resolve(fileName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            // devolver la URL pública que expone WebConfig (/uploads/**)
            return "/uploads/" + fileName;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    @PostMapping("/productos/{id}/eliminar")
    public String eliminarProducto(@PathVariable("id") Integer id) {
        if (this.productoRepository == null || id == null) return "redirect:/admin/productos";
        try {
            Optional<Producto> pOpt = productoRepository.findById(id);
            if (pOpt.isPresent()) {
                // intentar eliminar inventario y productodetalle asociados primero para evitar problemas de FK
                try {
                    if (this.productoDetalleRepository != null && this.inventarioRepository != null) {
                        java.util.List<ProductoDetalle> detalles = productoDetalleRepository.findByIdProducto_Id(id);
                        if (detalles != null && !detalles.isEmpty()) {
                            for (ProductoDetalle pd : detalles) {
                                try {
                                    Optional<Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(pd.getId());
                                    invOpt.ifPresent(inv -> { try { inventarioRepository.delete(inv); } catch (Exception e) { } });
                                } catch (Exception e) { }
                            }
                            try { productoDetalleRepository.deleteAll(detalles); } catch (Exception e) { }
                        }
                    }
                } catch (Exception ex) {
                    // continuar con la eliminación del producto aunque no se hayan borrado detalles
                }

                try {
                    productoRepository.deleteById(id);
                } catch (Exception e) {
                    // fallback: intentar eliminar por entidad
                    try { productoRepository.delete(pOpt.get()); } catch (Exception ex) { System.out.println("[eliminarProducto] error al eliminar producto: " + ex.getMessage()); }
                }
            }
        } catch (Exception ex) {
            System.out.println("[eliminarProducto] error: " + ex.getMessage());
        }
        return "redirect:/admin/productos";
    }

    @GetMapping("/productos/{id}/eliminar")
    public String eliminarProductoGet(@PathVariable("id") Integer id) {

        return "redirect:/admin/productos";
    }

    @PostMapping("/inventario")
    public String crearInventario(@RequestParam(value = "productoDetalleId", required = false) Integer productoDetalleId,
                                  @RequestParam(value = "stock", required = false) Integer stock,
                                  @RequestParam(value = "stockMinimo", required = false) Integer stockMinimo,
                                  @RequestParam(value = "sku", required = false) String sku,
                                  @RequestParam(value = "descripcion", required = false) String descripcion) {
        if (productoDetalleId == null || this.productoDetalleRepository == null || this.inventarioRepository == null) return "redirect:/admin/inventario";
        try {
            Optional<ProductoDetalle> pdOpt = productoDetalleRepository.findById(productoDetalleId);
            if (pdOpt.isEmpty()) return "redirect:/admin/inventario";
            // si ya existe inventario para esa variante, redirigir o actualizar
            Optional<Inventario> existing = inventarioRepository.findByIdProductoDetalle_Id(productoDetalleId);
            Inventario inv = existing.orElse(new Inventario());
            inv.setIdProductoDetalle(pdOpt.get());
            inv.setStock(stock != null ? stock : (inv.getStock() != null ? inv.getStock() : 0));
            inv.setStockMinimo(stockMinimo != null ? stockMinimo : (inv.getStockMinimo() != null ? inv.getStockMinimo() : 0));
            inv.setSku(sku != null ? sku.trim() : inv.getSku());
            inv.setDescripcion(descripcion != null ? descripcion.trim() : inv.getDescripcion());
            inventarioRepository.save(inv);
        } catch (Exception ex) {
            System.out.println("[crearInventario] error: " + ex.getMessage());
        }
        return "redirect:/admin/inventario";
    }

    @PostMapping("/inventario/{id}/editar")
    public String editarInventario(@PathVariable("id") Integer id,
                                   @RequestParam(value = "productoDetalleId", required = false) Integer productoDetalleId,
                                   @RequestParam(value = "stock", required = false) String stockStr,
                                   @RequestParam(value = "stockMinimo", required = false) String stockMinStr,
                                   @RequestParam(value = "sku", required = false) String sku,
                                   @RequestParam(value = "descripcion", required = false) String descripcion) {
        if (id == null || this.inventarioRepository == null) return "redirect:/admin/inventario";
        try {
            Optional<Inventario> invOpt = inventarioRepository.findById(id);
            if (invOpt.isEmpty()) return "redirect:/admin/inventario";
            Inventario inv = invOpt.get();
            System.out.println("[editarInventario] recibido id=" + id + ", productoDetalleId=" + productoDetalleId + ", stockStr='" + stockStr + "', stockMinStr='" + stockMinStr + "', sku='" + sku + "', descripcion='" + descripcion + "'");
            if (productoDetalleId != null && this.productoDetalleRepository != null) {
                Optional<ProductoDetalle> pdOpt = productoDetalleRepository.findById(productoDetalleId);
                pdOpt.ifPresent(inv::setIdProductoDetalle);
            }
            // parsear stock seguro (soporta cadena vacía)
            if (stockStr != null && !stockStr.trim().isEmpty()) {
                try { inv.setStock(Integer.parseInt(stockStr.trim())); } catch (NumberFormatException nfe) { System.out.println("[editarInventario] stock parse error: " + nfe.getMessage()); }
            }
            if (stockMinStr != null && !stockMinStr.trim().isEmpty()) {
                try { inv.setStockMinimo(Integer.parseInt(stockMinStr.trim())); } catch (NumberFormatException nfe) { System.out.println("[editarInventario] stockMin parse error: " + nfe.getMessage()); }
            }
            if (sku != null) inv.setSku(sku.trim());
            if (descripcion != null) inv.setDescripcion(descripcion.trim());
            inventarioRepository.save(inv);
        } catch (Exception ex) {
            System.out.println("[editarInventario] error: " + ex.getMessage());
        }
        return "redirect:/admin/inventario";
    }

    @PostMapping("/inventario/{id}/increment")
    public String incrementarInventario(@PathVariable("id") Integer id) {
        if (id == null || this.inventarioRepository == null) return "redirect:/admin/inventario";
        try {
            Optional<Inventario> invOpt = inventarioRepository.findById(id);
            if (invOpt.isPresent()) {
                Inventario inv = invOpt.get();
                Integer current = inv.getStock() != null ? inv.getStock() : 0;
                inv.setStock(current + 1);
                inventarioRepository.save(inv);
            }
        } catch (Exception ex) {
            System.out.println("[incrementarInventario] error: " + ex.getMessage());
        }
        return "redirect:/admin/inventario";
    }

    @PostMapping("/inventario/{id}/decrement")
    public String decrementarInventario(@PathVariable("id") Integer id) {
        if (id == null || this.inventarioRepository == null) return "redirect:/admin/inventario";
        try {
            Optional<Inventario> invOpt = inventarioRepository.findById(id);
            if (invOpt.isPresent()) {
                Inventario inv = invOpt.get();
                Integer current = inv.getStock() != null ? inv.getStock() : 0;
                inv.setStock(Math.max(0, current - 1));
                inventarioRepository.save(inv);
            }
        } catch (Exception ex) {
            System.out.println("[decrementarInventario] error: " + ex.getMessage());
        }
        return "redirect:/admin/inventario";
    }

    @PostMapping("/inventario/{id}/eliminar")
    public String eliminarInventario(@PathVariable("id") Integer id) {
        if (id == null || this.inventarioRepository == null) return "redirect:/admin/inventario";
        try {
            inventarioRepository.deleteById(id);
        } catch (Exception ex) {
            System.out.println("[eliminarInventario] error: " + ex.getMessage());
        }
        return "redirect:/admin/inventario";
    }

}
