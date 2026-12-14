package com.guilhermebdpaula.pedidos.infra.kafka;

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
@Table(name = "evento_processado")
public class EventoProcessado implements Persistable<UUID> {

    @Id
    @Column(name = "evento_id")
    private UUID eventoId;

    @Column(name = "processado_em", nullable = false)
    private Instant processadoEm;

    @Transient
    private boolean novo = true;

    protected EventoProcessado() {
    }

    public EventoProcessado(UUID eventoId) {
        this.eventoId = eventoId;
        this.processadoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    @PostLoad
    @PostPersist
    void marcarExistente() {
        this.novo = false;
    }

    @Override
    public UUID getId() {
        return eventoId;
    }

    @Override
    public boolean isNew() {
        return novo;
    }
}
