package com.guilhermebdpaula.pedidos.infra.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

@Configuration
public class KafkaConfig {

    private static final int PARTICOES = 3;

    @Bean
    NewTopic pedidosCriados() {
        return TopicBuilder.name(Topicos.PEDIDOS_CRIADOS).partitions(PARTICOES).replicas(1).build();
    }

    // mesma quantidade de partições: a DLT recebe na partição do registro original
    @Bean
    NewTopic pedidosCriadosDlt() {
        return TopicBuilder.name(Topicos.PEDIDOS_CRIADOS_DLT).partitions(PARTICOES).replicas(1).build();
    }

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        var backOff = new ExponentialBackOff(500L, 2.0);
        backOff.setMaxElapsedTime(5_000L);

        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (registro, erro) -> new TopicPartition(Topicos.PEDIDOS_CRIADOS_DLT, registro.partition()));
        var handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(EventoInvalidoException.class);
        return handler;
    }
}
