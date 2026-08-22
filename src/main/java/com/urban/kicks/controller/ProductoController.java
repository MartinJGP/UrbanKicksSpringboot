package com.urban.kicks.controller;

import com.urban.kicks.Modelos.Categoria;
import com.urban.kicks.Modelos.Producto;
import com.urban.kicks.Modelos.ProductoDetalle;
import com.urban.kicks.Modelos.Inventario;
import com.urban.kicks.servicios.CategoriaService;
import com.urban.kicks.servicios.ProductoService;
import com.urban.kicks.repositorios.InventarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.*;

@Controller
public class ProductoController {

    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final InventarioRepository inventarioRepository;

    @Autowired
    public ProductoController(ProductoService productoService, CategoriaService categoriaService, InventarioRepository inventarioRepository) {
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.inventarioRepository = inventarioRepository;
    }

    @GetMapping("/productos")
    public String listarProductos(@RequestParam(value = "search", required = false) String search,
                                  @RequestParam(value = "categoria", required = false) Integer categoriaId,
                                  Model model) {
        List<Producto> productos = productoService.listar(search, categoriaId);
        List<Categoria> categorias = categoriaService.listarTodas();

        model.addAttribute("productos", productos);
        model.addAttribute("categorias", categorias);
        model.addAttribute("search", search);
        model.addAttribute("categoriaSeleccionada", categoriaId);

        return "productos";
    }

    @GetMapping("/producto/{id}")
    public String detalleProducto(@PathVariable("id") Integer id, Model model) {
        Producto producto = productoService.obtenerPorId(id);
        if (producto == null) {
            return "error/404";
        }
        List<ProductoDetalle> detalles = productoService.obtenerDetallesPorProductoId(id);


        Map<String, List<Map<String, Object>>> availabilityMap = new LinkedHashMap<>();
        Set<Map<String, Object>> colorsSet = new LinkedHashSet<>();

        for (ProductoDetalle pd : detalles) {
            Integer tallaId = pd.getIdTalla() != null ? pd.getIdTalla().getId() : null;
            String tallaKey = tallaId != null ? String.valueOf(tallaId) : "-";
            Integer colorId = null;
            try { colorId = Integer.valueOf(pd.getColor().replaceAll("[^0-9]", "")); } catch (Exception ex) { colorId = null; }

            String colorName = pd.getColor() != null ? pd.getColor() : "-";

            Optional<Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(pd.getId());
            int stock = 0;
            if (invOpt.isPresent()) stock = invOpt.get().getStock() != null ? invOpt.get().getStock() : 0;

            List<Map<String, Object>> list = availabilityMap.computeIfAbsent(tallaKey, k -> new ArrayList<>());
            Map<String, Object> entry = new HashMap<>();
            entry.put("colorId", colorId != null ? colorId : colorName);
            entry.put("colorName", colorName);
            entry.put("stock", stock);
            list.add(entry);

            Map<String, Object> colorItem = new HashMap<>();
            colorItem.put("id", colorId != null ? colorId : colorName);
            colorItem.put("name", colorName);
            colorsSet.add(colorItem);
        }

        // Construir tallas lista
        List<Map<String, Object>> tallaList = new ArrayList<>();
        for (ProductoDetalle pd : detalles) {
            if (pd.getIdTalla() == null) continue;
            Map<String, Object> t = new HashMap<>();
            t.put("id", pd.getIdTalla().getId());
            t.put("name", pd.getIdTalla().getDescripcion());
            if (!tallaList.contains(t)) tallaList.add(t);
        }

        List<Map<String, Object>> colorsList = new ArrayList<>(colorsSet);

        model.addAttribute("producto", producto);
        model.addAttribute("detalles", detalles);
        model.addAttribute("availabilityMap", availabilityMap);
        model.addAttribute("sizes", tallaList);
        model.addAttribute("colors", colorsList);


        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> productData = new HashMap<>();
            productData.put("productId", producto.getId());
            productData.put("sizes", tallaList);
            productData.put("colors", colorsList);
            productData.put("availabilityMap", availabilityMap);
            String json = mapper.writeValueAsString(productData);
            model.addAttribute("productDataJson", json);
            model.addAttribute("productData", productData);
        } catch (Exception ex) {
            model.addAttribute("productDataJson", "{}" );
            model.addAttribute("productData", new HashMap<String,Object>());
        }

        return "detalleProducto";
    }
}
