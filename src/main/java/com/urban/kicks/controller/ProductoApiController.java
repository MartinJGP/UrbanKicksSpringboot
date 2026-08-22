package com.urban.kicks.controller;

import com.urban.kicks.Modelos.Inventario;
import com.urban.kicks.Modelos.Producto;
import com.urban.kicks.Modelos.ProductoDetalle;
import com.urban.kicks.Modelos.Talla;
import com.urban.kicks.dto.AvailabilityDTO;
import com.urban.kicks.dto.ColorDTO;
import com.urban.kicks.dto.ColorStockDTO;
import com.urban.kicks.dto.SizeDTO;
import com.urban.kicks.repositorios.InventarioRepository;
import com.urban.kicks.repositorios.ProductoDetalleRepository;
import com.urban.kicks.repositorios.ProductoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/productos")
public class ProductoApiController {

    private final ProductoRepository productoRepository;
    private final ProductoDetalleRepository productoDetalleRepository;
    private final InventarioRepository inventarioRepository;

    public ProductoApiController(ProductoRepository productoRepository,
                                 ProductoDetalleRepository productoDetalleRepository,
                                 InventarioRepository inventarioRepository) {
        this.productoRepository = productoRepository;
        this.productoDetalleRepository = productoDetalleRepository;
        this.inventarioRepository = inventarioRepository;
    }

    @GetMapping("/{productId}/tallas-colores")
    public ResponseEntity<?> getTallasYColores(@PathVariable Integer productId){
        Optional<Producto> pOpt = productoRepository.findById(productId);
        if(pOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error","Producto no encontrado"));
        List<ProductoDetalle> detalles = productoDetalleRepository.findByIdProducto_Id(productId);
        Map<Integer, Talla> tallaMap = new LinkedHashMap<>();
        Map<String, Integer> colorIndexMap = new LinkedHashMap<>();
        List<ColorDTO> colors = new ArrayList<>();


        Map<Integer, List<ColorStockDTO>> availabilityMap = new LinkedHashMap<>();

        for(ProductoDetalle d : detalles){
            Integer tallaId = d.getIdTalla() != null ? d.getIdTalla().getId() : null;
            if(tallaId != null && !tallaMap.containsKey(tallaId)){
                tallaMap.put(tallaId, d.getIdTalla());
            }
            String colorName = d.getColor();
            Integer colorId = colorName == null ? 0 : colorName.hashCode();
            if(!colorIndexMap.containsKey(colorName)){
                colorIndexMap.put(colorName, colorId);
                colors.add(new ColorDTO(colorId, colorName, null, true, null));
            }

            Integer stock = 0;
            var invOpt = inventarioRepository.findByIdProductoDetalle_Id(d.getId());
            if(invOpt.isPresent()) stock = invOpt.get().getStock();

            availabilityMap.computeIfAbsent(tallaId, k -> new ArrayList<>());
            availabilityMap.get(tallaId).add(new ColorStockDTO(colorId, stock));
        }

        List<SizeDTO> sizes = tallaMap.values().stream()
                .map(t -> new SizeDTO(t.getId(), t.getDescripcion(), true))
                .collect(Collectors.toList());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("productId", productId);
        resp.put("sizes", sizes);
        resp.put("colors", colors);

        Map<String, List<ColorStockDTO>> avMapStr = new LinkedHashMap<>();
        availabilityMap.forEach((k,v) -> avMapStr.put(String.valueOf(k), v));
        resp.put("availabilityMap", avMapStr);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{productId}/disponibilidad")
    public ResponseEntity<?> checkDisponibilidad(@PathVariable Integer productId,
                                                 @RequestParam Integer tallaId,
                                                 @RequestParam Integer colorId){
        Optional<Producto> pOpt = productoRepository.findById(productId);
        if(pOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error","Producto no encontrado"));

        Producto producto = pOpt.get();
        // buscar ProductoDetalle que combine producto, talla y color (por color comparar nombre hash)
        List<ProductoDetalle> detalles = productoDetalleRepository.findByIdProducto_Id(productId);
        ProductoDetalle match = null;
        for(ProductoDetalle d : detalles){
            Integer tId = d.getIdTalla() != null ? d.getIdTalla().getId() : null;
            if(tId != null && tId.equals(tallaId)){
                String colorName = d.getColor();
                if(colorName != null && colorName.hashCode() == colorId){
                    match = d; break;
                }
            }
        }
        if(match == null) return ResponseEntity.status(404).body(Map.of("error","Combinación no encontrada"));
        // buscar inventario
        Integer stock = 0;
        var invOpt = inventarioRepository.findByIdProductoDetalle_Id(match.getId());
        if(invOpt.isPresent()) stock = invOpt.get().getStock();
        BigDecimal price = producto.getPrecio();
        AvailabilityDTO dto = new AvailabilityDTO(productId, tallaId, colorId, stock > 0, stock, price);
        return ResponseEntity.ok(dto);
    }
}
