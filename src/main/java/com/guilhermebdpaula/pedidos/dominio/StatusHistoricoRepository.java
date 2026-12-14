package com.guilhermebdpaula.pedidos.dominio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StatusHistoricoRepository extends JpaRepository<StatusHistorico, Long> {

    long countByPedidoId(UUID pedidoId);
}
