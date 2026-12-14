package com.guilhermebdpaula.pedidos.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Entity
public class Pedido {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String cliente;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusPedido status;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    private Long versao;

    protected Pedido() {
    }

    private Pedido(String cliente, BigDecimal valorTotal) {
        if (cliente == null || cliente.isBlank()) {
            throw new IllegalArgumentException("Cliente é obrigatório");
        }
        if (valorTotal == null || valorTotal.signum() <= 0) {
            throw new IllegalArgumentException("Valor total deve ser positivo");
        }
        this.id = UUID.randomUUID();
        this.cliente = cliente;
        this.valorTotal = valorTotal;
        this.status = StatusPedido.AGUARDANDO_PAGAMENTO;
        this.criadoEm = agora();
        this.atualizadoEm = this.criadoEm;
    }

    public static Pedido criar(String cliente, BigDecimal valorTotal) {
        return new Pedido(cliente, valorTotal);
    }

    public void confirmar() {
        mudarStatus(StatusPedido.CONFIRMADO);
    }

    public void recusar() {
        mudarStatus(StatusPedido.RECUSADO);
    }

    private void mudarStatus(StatusPedido novo) {
        if (status != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new IllegalStateException("Pedido %s já está %s".formatted(id, status));
        }
        this.status = Objects.requireNonNull(novo);
        this.atualizadoEm = agora();
    }

    private static Instant agora() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public String getCliente() {
        return cliente;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
