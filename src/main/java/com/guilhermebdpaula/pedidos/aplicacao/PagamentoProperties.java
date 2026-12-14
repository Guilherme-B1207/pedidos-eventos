package com.guilhermebdpaula.pedidos.aplicacao;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties("app.pagamento")
public record PagamentoProperties(BigDecimal limiteAprovacao) {
}
