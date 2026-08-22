package com.urban.kicks.servicios.impl;

import com.urban.kicks.repositorios.PedidoRepository;
import com.urban.kicks.servicios.PedidoService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class PedidoServiceImpl implements PedidoService {

    private final PedidoRepository pedidoRepository;

    public PedidoServiceImpl(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Override
    public long countOrdersToday() {

        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Instant start = today.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant end = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        List<?> pedidos = pedidoRepository.findAll().stream()
                .filter(p -> p.getFecha() != null && !p.getFecha().isBefore(start) && p.getFecha().isBefore(end))
                .toList();
        return pedidos.size();
    }

    @Override
    public double sumSalesToday() {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Instant start = today.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant end = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        return pedidoRepository.findAll().stream()
                .filter(p -> p.getFecha() != null && !p.getFecha().isBefore(start) && p.getFecha().isBefore(end))
                .map(p -> p.getTotalPedido() != null ? p.getTotalPedido().doubleValue() : 0.0)
                .reduce(0.0, Double::sum);
    }
}
