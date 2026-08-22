package com.urban.kicks.repositorios;

import com.urban.kicks.Modelos.ComprobantePago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ComprobantePagoRepository extends JpaRepository<ComprobantePago, Integer> {
    Optional<ComprobantePago> findByIdPedido_Id(Integer pedidoId);
}
