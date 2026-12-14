package com.guilhermebdpaula.pedidos.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "status_historico")
public class StatusHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pedido_id", nullable = false)
    private UUID pedidoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusPedido status;

    @Column(name = "evento_id", nullable = false)
    private UUID eventoId;

    @Column(name = "registrado_em", nullable = false)
    private Instant registradoEm;

    protected StatusHistorico() {
    }

    public StatusHistorico(UUID pedidoId, StatusPedido status, UUID eventoId) {
        this.pedidoId = pedidoId;
        this.status = status;
        this.eventoId = eventoId;
        this.registradoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getPedidoId() {
        return pedidoId;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public UUID getEventoId() {
        return eventoId;
    }
}
