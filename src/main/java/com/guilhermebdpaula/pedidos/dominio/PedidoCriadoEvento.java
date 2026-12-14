package com.guilhermebdpaula.pedidos.dominio;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PedidoCriadoEvento(
        UUID eventoId,
        UUID pedidoId,
        String cliente,
        BigDecimal valorTotal,
        Instant criadoEm) {

    public static PedidoCriadoEvento de(Pedido pedido) {
        return new PedidoCriadoEvento(
                UUID.randomUUID(),
                pedido.getId(),
                pedido.getCliente(),
                pedido.getValorTotal(),
                pedido.getCriadoEm());
    }
}
