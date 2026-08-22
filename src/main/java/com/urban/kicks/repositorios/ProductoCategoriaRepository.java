package com.urban.kicks.repositorios;

import com.urban.kicks.Modelos.ProductoCategoria;
import com.urban.kicks.Modelos.ProductoCategoriaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductoCategoriaRepository extends JpaRepository<ProductoCategoria, ProductoCategoriaId> {
}

