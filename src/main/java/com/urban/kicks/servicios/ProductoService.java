package com.urban.kicks.servicios;

import com.urban.kicks.Modelos.Producto;
import com.urban.kicks.Modelos.ProductoDetalle;

import java.util.List;

public interface ProductoService {
    List<Producto> listar(String search, Integer categoriaId);
    Producto obtenerPorId(Integer id);
    List<ProductoDetalle> obtenerDetallesPorProductoId(Integer id);
}