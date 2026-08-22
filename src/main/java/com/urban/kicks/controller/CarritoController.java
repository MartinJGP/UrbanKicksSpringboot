package com.urban.kicks.controller;


import com.urban.kicks.Modelos.Inventario;
import com.urban.kicks.Modelos.Pedido;
import com.urban.kicks.Modelos.PedidoDetalle;
import com.urban.kicks.Modelos.Producto;
import com.urban.kicks.Modelos.ProductoDetalle;
import com.urban.kicks.Modelos.Usuario;
import com.urban.kicks.dto.CartItemRequest;
import com.urban.kicks.repositorios.InventarioRepository;
import com.urban.kicks.repositorios.PedidoDetalleRepository;
import com.urban.kicks.repositorios.PedidoRepository;
import com.urban.kicks.repositorios.ProductoDetalleRepository;
import com.urban.kicks.repositorios.ProductoRepository;
import com.urban.kicks.repositorios.UsuarioRepository;
import com.urban.kicks.repositorios.ComprobantePagoRepository;
import com.urban.kicks.Modelos.ComprobantePago;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.time.Instant;

@Controller
public class CarritoController {

    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;
    private final PedidoDetalleRepository pedidoDetalleRepository;
    private final ProductoDetalleRepository productoDetalleRepository;
    private final InventarioRepository inventarioRepository;
    private final ComprobantePagoRepository comprobantePagoRepository;

    public CarritoController(UsuarioRepository usuarioRepository,
                             PedidoRepository pedidoRepository,
                             PedidoDetalleRepository pedidoDetalleRepository,
                             ProductoDetalleRepository productoDetalleRepository,
                             InventarioRepository inventarioRepository,
                             ComprobantePagoRepository comprobantePagoRepository){
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.pedidoDetalleRepository = pedidoDetalleRepository;
        this.productoDetalleRepository = productoDetalleRepository;
        this.inventarioRepository = inventarioRepository;
        this.comprobantePagoRepository = comprobantePagoRepository;
    }

    private Usuario getOrCreateGuestUser(){
        // intentar obtener usuario autenticado
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)){
            String name = auth.getName();
            if(name != null){
                Optional<Usuario> u = usuarioRepository.findByCorreo(name);
                if(u.isPresent()) return u.get();
            }
        }

        Optional<Usuario> maybe = usuarioRepository.findById(1);
        if(maybe.isPresent()) return maybe.get();

        Usuario guest = new Usuario();
        guest.setUsuario("guest");
        guest.setCorreo("guest@local");
        guest.setPassword("guest");
        guest.setRol("GUEST");
        guest.setNombre("Invitado");
        guest.setApellido("");
        usuarioRepository.save(guest);
        return guest;
    }

    @PostMapping(value = "/carrito/add", consumes = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
    public String addToCartJson(@RequestBody CartItemRequest req) {

        if (req == null) return "redirect:/productos";
        return processAddToCart(req.getProductId(), req.getTallaId(), req.getColorId() != null ? String.valueOf(req.getColorId()) : null, req.getQuantity());
    }

    @PostMapping(value = "/carrito/add", consumes = org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public String addToCartForm(@RequestParam(value = "productId", required = false) Integer productId,
                                @RequestParam(value = "tallaId", required = false) Integer tallaId,
                                @RequestParam(value = "colorId", required = false) String colorIdStr,
                                @RequestParam(value = "quantity", required = false) Integer quantity) {

        return processAddToCart(productId, tallaId, colorIdStr, quantity);
    }


    private String processAddToCart(Integer pid, Integer tid, String colorStr, Integer qty) {
        if (pid == null || tid == null || colorStr == null || qty == null) {
            return "redirect:/productos";
        }

        List<ProductoDetalle> detalles = productoDetalleRepository.findByIdProducto_Id(pid);
        ProductoDetalle match = null;
        for (ProductoDetalle d : detalles) {
            Integer tId = d.getIdTalla() != null ? d.getIdTalla().getId() : null;
            if (tId != null && tId.equals(tid)) {
                String colorName = d.getColor();
                String reqColorStr = colorStr;
                boolean colorMatches = false;
                if (colorName != null && reqColorStr != null) {
                    if (colorName.equalsIgnoreCase(reqColorStr)) colorMatches = true;
                    try { if (Integer.valueOf(reqColorStr).equals(Integer.valueOf(colorName))) colorMatches = true; } catch (Exception e) {}
                    try { if (String.valueOf(colorName.hashCode()).equals(reqColorStr)) colorMatches = true; } catch (Exception e) {}
                }
                if (colorMatches) { match = d; break; }
            }
        }
        if (match == null) return "redirect:/productos";

        // obtener stock
        Integer stock = 0;
        Optional<Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(match.getId());
        if (invOpt.isPresent()) stock = invOpt.get().getStock();
        if (stock < qty) {
            return "redirect:/productos/" + pid;
        }

        Usuario u = getOrCreateGuestUser();
        Pedido pedido = pedidoRepository.findByIdUsuario_IdAndEstado(u.getId(), "CARRITO").orElse(null);
        if (pedido == null) {
            pedido = new Pedido();
            pedido.setIdUsuario(u);
            pedido.setEstado("CARRITO");
            // registrar fecha de creación del carrito
            pedido.setFecha(Instant.now());
            pedido.setTotalPedido(BigDecimal.ZERO);
            pedidoRepository.save(pedido);
        }

        PedidoDetalle pd = new PedidoDetalle();
        pd.setIdPedido(pedido);
        pd.setIdProductoDetalle(match);
        pd.setCantidad(qty);
        Producto prod = match.getIdProducto();
        BigDecimal price = prod != null ? prod.getPrecio() : BigDecimal.ZERO;
        pd.setPrecioUnitario(price);
        pd.setSubtotal(price.multiply(BigDecimal.valueOf(qty)));
        pedidoDetalleRepository.save(pd);

        BigDecimal total = BigDecimal.ZERO;
        for (PedidoDetalle d : pedidoDetalleRepository.findAll()) {
            if (d.getIdPedido() != null && d.getIdPedido().getId().equals(pedido.getId())) {
                total = total.add(d.getSubtotal());
            }
        }
        pedido.setTotalPedido(total);
        pedidoRepository.save(pedido);

        return "redirect:/carrito";
    }

    @GetMapping("/carrito")
    public String viewCart(Model model){
        Usuario u = getOrCreateGuestUser();
        Pedido pedido = pedidoRepository.findByIdUsuario_IdAndEstado(u.getId(), "CARRITO").orElse(null);
        List<PedidoDetalle> items = List.of();
        if(pedido != null){
            // obtener solo los detalles de este pedido
            items = pedidoDetalleRepository.findAll().stream().filter(d -> d.getIdPedido() != null && d.getIdPedido().getId().equals(pedido.getId())).toList();
        }
        model.addAttribute("pedido", pedido);
        model.addAttribute("items", items);
        return "carrito";
    }

    @PostMapping("/carrito/remove/{id}")
    public String removeItem(@PathVariable Integer id){
        Usuario u = getOrCreateGuestUser();
        Pedido pedido = pedidoRepository.findByIdUsuario_IdAndEstado(u.getId(), "CARRITO").orElse(null);
        if(pedido == null) return "redirect:/carrito";
        Optional<PedidoDetalle> detOpt = pedidoDetalleRepository.findById(id);
        if(detOpt.isPresent()){
            PedidoDetalle det = detOpt.get();
            if(det.getIdPedido() != null && det.getIdPedido().getId().equals(pedido.getId())){
                pedidoDetalleRepository.delete(det);
                // recalcular total
                BigDecimal total = BigDecimal.ZERO;
                for(PedidoDetalle d : pedidoDetalleRepository.findAll()){
                    if(d.getIdPedido() != null && d.getIdPedido().getId().equals(pedido.getId())){
                        total = total.add(d.getSubtotal());
                    }
                }
                pedido.setTotalPedido(total);
                pedidoRepository.save(pedido);
            }
        }
        return "redirect:/carrito";
    }

    @GetMapping("/carrito/add")
    public String addToCartGet(HttpServletRequest request) {

        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) return "redirect:" + referer;
        return "redirect:/productos";
    }

    @PostMapping("/checkout")
    public String checkout(Model model){
        Usuario u = getOrCreateGuestUser();
        Pedido pedido = pedidoRepository.findByIdUsuario_IdAndEstado(u.getId(), "CARRITO").orElse(null);
        if (pedido == null) return "redirect:/carrito";


        List<PedidoDetalle> items = pedidoDetalleRepository.findAll().stream().filter(d -> d.getIdPedido() != null && d.getIdPedido().getId().equals(pedido.getId())).toList();
        if (items.isEmpty()) return "redirect:/carrito";

        pedido.setFecha(Instant.now());
        pedido.setEstado("PENDIENTE");
        pedidoRepository.save(pedido);

        // generar comprobante aleatorio asociado al pedido guardado
        ComprobantePago cp = new ComprobantePago();
        cp.setIdPedido(pedido);
        cp.setIdUsuario(pedido.getIdUsuario() != null ? pedido.getIdUsuario() : null);
        cp.setMetodoPago("SIMULADO");
        cp.setNumeroComprobante("CP-" + java.util.UUID.randomUUID().toString().substring(0,8).toUpperCase());
        cp.setCodigoPago("COD-" + (int)(Math.random()*900000 + 100000));
        cp.setNombrePago(u.getNombre() != null ? u.getNombre() : u.getUsuario());
        cp.setDniPago(u.getDni() != null ? u.getDni() : "");
        cp.setObservaciones("Pago simulado");
        cp.setMontoTotal(pedido.getTotalPedido() != null ? pedido.getTotalPedido() : BigDecimal.ZERO);
        cp.setEstado("CONFIRMADO");
        cp.setTipoComprobante("BOLETA");
        comprobantePagoRepository.save(cp);

        // reducir stock en inventario
        for (PedidoDetalle pd : items) {
            if (pd.getIdProductoDetalle() == null) continue;
            Integer pdId = pd.getIdProductoDetalle().getId();
            Optional<Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(pdId);
            if (invOpt.isPresent()) {
                Inventario inv = invOpt.get();
                Integer current = inv.getStock() != null ? inv.getStock() : 0;
                Integer reduce = pd.getCantidad() != null ? pd.getCantidad() : 0;
                inv.setStock(Math.max(0, current - reduce));
                // Asegurar que 'sku' cumple la validación (@NotBlank). Si está vacío, le ponemos un valor por defecto.
                try {
                    String sku = inv.getSku();
                    if (sku == null || sku.trim().isEmpty()) {
                        String gen = "INV-" + (inv.getId() != null ? inv.getId() : "PD" + (pdId != null ? pdId : ""));
                        inv.setSku(gen);
                    }
                } catch (Exception ex) {
                    // en caso de algún problema, evitar bloquear el flujo: asignar un SKU temporal
                    if (inv.getSku() == null || inv.getSku().trim().isEmpty()) inv.setSku("INV-UNKNOWN");
                }
                inventarioRepository.save(inv);
            }
        }

        return "redirect:/checkout/success/" + cp.getId();
    }

    @GetMapping("/checkout/success/{id}")
    public String checkoutSuccess(@PathVariable("id") Integer id, Model model){
        Optional<ComprobantePago> cpOpt = comprobantePagoRepository.findById(id);
        if (cpOpt.isEmpty()) return "redirect:/productos";
        ComprobantePago cp = cpOpt.get();
        Pedido pedido = cp.getIdPedido();
        List<PedidoDetalle> items = pedidoDetalleRepository.findAll().stream().filter(d -> d.getIdPedido() != null && d.getIdPedido().getId().equals(pedido.getId())).toList();
        model.addAttribute("comprobante", cp);
        model.addAttribute("pedido", pedido);
        model.addAttribute("items", items);
        return "checkout/success";
    }
}
