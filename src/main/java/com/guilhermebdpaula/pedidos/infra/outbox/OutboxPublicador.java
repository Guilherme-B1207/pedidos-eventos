package com.guilhermebdpaula.pedidos.infra.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxPublicador {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublicador.class);

    private final OutboxEventoRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxProperties properties;

    public OutboxPublicador(OutboxEventoRepository repository,
                            KafkaTemplate<String, String> kafkaTemplate,
                            OutboxProperties properties) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.outbox.intervalo-ms}")
    @Transactional
    public int publicarPendentes() {
        List<OutboxEvento> pendentes = repository.travarPendentes(properties.lote());
        for (OutboxEvento evento : pendentes) {
            enviar(evento);
            evento.marcarPublicado();
        }
        if (!pendentes.isEmpty()) {
            log.info("Outbox: {} evento(s) publicado(s)", pendentes.size());
        }
        return pendentes.size();
    }

    private void enviar(OutboxEvento evento) {
        try {
            kafkaTemplate.send(evento.getTopico(), evento.getAgregadoId().toString(), evento.getPayload())
                    .get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publicação interrompida", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Falha ao publicar evento " + evento.getId(), e);
        }
    }
}
