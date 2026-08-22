package com.urban.kicks.repositorios;

import com.urban.kicks.Modelos.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventarioRepository extends JpaRepository<Inventario, Integer> {
    Optional<Inventario> findByIdProductoDetalle_Id(Integer productoDetalleId);
    Optional<Inventario> findBySku(String sku);
    boolean existsBySku(String sku);
}
