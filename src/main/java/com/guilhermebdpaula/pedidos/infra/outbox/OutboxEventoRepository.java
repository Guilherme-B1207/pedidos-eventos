package com.guilhermebdpaula.pedidos.infra.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutboxEventoRepository extends JpaRepository<OutboxEvento, UUID> {

    @Query(value = """
            select * from outbox_evento
            where publicado_em is null
            order by criado_em
            limit :lote
            for update skip locked
            """, nativeQuery = true)
    List<OutboxEvento> travarPendentes(@Param("lote") int lote);

    List<OutboxEvento> findByAgregadoId(UUID agregadoId);
}
