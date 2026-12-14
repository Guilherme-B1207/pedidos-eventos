package com.guilhermebdpaula.pedidos.infra.kafka;

public class EventoInvalidoException extends RuntimeException {

    public EventoInvalidoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
