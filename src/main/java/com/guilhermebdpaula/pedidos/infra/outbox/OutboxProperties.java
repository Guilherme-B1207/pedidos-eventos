package com.guilhermebdpaula.pedidos.infra.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.outbox")
public record OutboxProperties(long intervaloMs, int lote) {
}
