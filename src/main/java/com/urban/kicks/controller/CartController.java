package com.urban.kicks.controller;

import com.urban.kicks.Modelos.Inventario;
import com.urban.kicks.Modelos.ProductoDetalle;
import com.urban.kicks.dto.CartItemRequest;
import com.urban.kicks.dto.CartValidationResponse;
import com.urban.kicks.repositorios.InventarioRepository;
import com.urban.kicks.repositorios.ProductoDetalleRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/carrito")
public class CartController {

    private final InventarioRepository inventarioRepository;
    private final ProductoDetalleRepository productoDetalleRepository;

    public CartController(InventarioRepository inventarioRepository,
                          ProductoDetalleRepository productoDetalleRepository){
        this.inventarioRepository = inventarioRepository;
        this.productoDetalleRepository = productoDetalleRepository;
    }

    // Valida si la cantidad solicitada está disponible
    @PostMapping("/validar")
    public ResponseEntity<?> validateCartItem(@RequestBody CartItemRequest req){
        if(req.getProductId() == null || req.getTallaId() == null || req.getColorId() == null || req.getQuantity() == null)
            return ResponseEntity.badRequest().body(new CartValidationResponse(false, 0, "Faltan parámetros"));

        // Encontrar el ProductoDetalle
        List<ProductoDetalle> detalles = productoDetalleRepository.findByIdProducto_Id(req.getProductId());
        ProductoDetalle match = null;
        for(ProductoDetalle d : detalles){
            Integer tId = d.getIdTalla() != null ? d.getIdTalla().getId() : null;
            if(tId != null && tId.equals(req.getTallaId())){
                String colorName = d.getColor();
                if(colorName != null && colorName.hashCode() == req.getColorId()){
                    match = d; break;
                }
            }
        }
        if(match == null) return ResponseEntity.status(404).body(new CartValidationResponse(false, 0, "Combinación no encontrada"));

        Integer stock = 0;
        var invOpt = inventarioRepository.findByIdProductoDetalle_Id(match.getId());
        if(invOpt.isPresent()) stock = invOpt.get().getStock();

        if(stock >= req.getQuantity()){
            return ResponseEntity.ok(new CartValidationResponse(true, stock, "Disponible"));
        } else if(stock > 0){
            return ResponseEntity.ok(new CartValidationResponse(false, stock, "Solo quedan " + stock + " unidades"));
        } else {
            return ResponseEntity.ok(new CartValidationResponse(false, 0, "Sin stock"));
        }
    }
}
