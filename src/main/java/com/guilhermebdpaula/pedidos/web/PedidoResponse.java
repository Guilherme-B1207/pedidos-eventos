package com.guilhermebdpaula.pedidos.web;

import com.guilhermebdpaula.pedidos.dominio.Pedido;
import com.guilhermebdpaula.pedidos.dominio.StatusPedido;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PedidoResponse(
        UUID id,
        String cliente,
        BigDecimal valorTotal,
        StatusPedido status,
        Instant criadoEm,
        Instant atualizadoEm) {

    public static PedidoResponse de(Pedido pedido) {
        return new PedidoResponse(
                pedido.getId(),
                pedido.getCliente(),
                pedido.getValorTotal(),
                pedido.getStatus(),
                pedido.getCriadoEm(),
                pedido.getAtualizadoEm());
    }
}
