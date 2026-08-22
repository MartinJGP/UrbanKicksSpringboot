package com.urban.kicks.repositorios;

import com.urban.kicks.Modelos.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {
    Optional<Pedido> findByIdUsuario_IdAndEstado(Integer usuarioId, String estado);
    List<Pedido> findByIdUsuario_Id(Integer usuarioId);
}
