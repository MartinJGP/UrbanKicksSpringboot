package com.urban.kicks.servicios.impl;

import com.urban.kicks.Modelos.Producto;
import com.urban.kicks.Modelos.ProductoDetalle;
import com.urban.kicks.repositorios.ProductoDetalleRepository;
import com.urban.kicks.repositorios.ProductoRepository;
import com.urban.kicks.repositorios.InventarioRepository;
import com.urban.kicks.servicios.ProductoService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productoRepository;
    private final ProductoDetalleRepository productoDetalleRepository;
    private final InventarioRepository inventarioRepository;

    public ProductoServiceImpl(ProductoRepository productoRepository, ProductoDetalleRepository productoDetalleRepository, InventarioRepository inventarioRepository) {
        this.productoRepository = productoRepository;
        this.productoDetalleRepository = productoDetalleRepository;
        this.inventarioRepository = inventarioRepository;
    }

    @Override
    public List<Producto> listar(String search, Integer categoriaId) {
        boolean hasSearch = StringUtils.hasText(search);
        List<Producto> results;
        if (categoriaId != null) {
            if (hasSearch) {
                results = productoRepository.findByNombreProductoContainingIgnoreCaseOrCategoria_NombreCategoriaContainingIgnoreCase(search, search);
            } else {
                results = productoRepository.findByCategoria_Id(categoriaId);
            }
        } else {
            if (hasSearch) {
                results = productoRepository.findByNombreProductoContainingIgnoreCase(search);
            } else {
                results = productoRepository.findAll();
            }
        }
        // Filtrar productos que no tienen existencias
        return results.stream().filter(p -> hasStock(p.getId())).collect(Collectors.toList());
    }

    @Override
    public Producto obtenerPorId(Integer id) {
        return productoRepository.findById(id).orElse(null);
    }

    public List<ProductoDetalle> obtenerDetallesPorProductoId(Integer productoId) {
        return productoDetalleRepository.findByIdProducto_Id(productoId);
    }

    private boolean hasStock(Integer productoId) {
        if (productoId == null) return false;
        List<ProductoDetalle> detalles = productoDetalleRepository.findByIdProducto_Id(productoId);
        for (ProductoDetalle pd : detalles) {
            if (pd == null || pd.getId() == null) continue;
            java.util.Optional<com.urban.kicks.Modelos.Inventario> invOpt = inventarioRepository.findByIdProductoDetalle_Id(pd.getId());
            if (invOpt.isPresent()) {
                Integer s = invOpt.get().getStock() != null ? invOpt.get().getStock() : 0;
                if (s > 0) return true;
            }
        }
        return false;
    }
}