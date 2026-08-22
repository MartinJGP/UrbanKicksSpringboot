package com.urban.kicks.repositorios;

import com.urban.kicks.Modelos.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer> {
    List<Producto> findByNombreProductoContainingIgnoreCase(String nombre);
    List<Producto> findByCategoria_Id(Integer categoriaId);
    List<Producto> findByNombreProductoContainingIgnoreCaseOrCategoria_NombreCategoriaContainingIgnoreCase(String nombre, String categoriaNombre);
}
