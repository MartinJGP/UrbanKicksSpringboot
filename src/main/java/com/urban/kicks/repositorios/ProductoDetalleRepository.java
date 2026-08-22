package com.urban.kicks.repositorios;

import com.urban.kicks.Modelos.ProductoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductoDetalleRepository extends JpaRepository<ProductoDetalle, Integer> {
    List<ProductoDetalle> findByIdProducto_Id(Integer productoId);
}
