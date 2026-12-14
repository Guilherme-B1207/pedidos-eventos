package com.guilhermebdpaula.pedidos.infra.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "outbox_evento")
public class OutboxEvento implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "agregado_id", nullable = false)
    private UUID agregadoId;

    @Column(nullable = false, length = 120)
    private String topico;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "publicado_em")
    private Instant publicadoEm;

    // id gerado na aplicação: sem isso o save() faz um SELECT antes do INSERT
    @Transient
    private boolean novo = true;

    protected OutboxEvento() {
    }

    public OutboxEvento(UUID id, UUID agregadoId, String topico, String payload) {
        this.id = id;
        this.agregadoId = agregadoId;
        this.topico = topico;
        this.payload = payload;
        this.criadoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void marcarPublicado() {
        this.publicadoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    @PostLoad
    @PostPersist
    void marcarExistente() {
        this.novo = false;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return novo;
    }

    public UUID getAgregadoId() {
        return agregadoId;
    }

    public String getTopico() {
        return topico;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getPublicadoEm() {
        return publicadoEm;
    }
}
