package com.guilhermebdpaula.pedidos.infra.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.guilhermebdpaula.pedidos.aplicacao.ProcessamentoPagamentoService;
import com.guilhermebdpaula.pedidos.dominio.PedidoCriadoEvento;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PagamentoListener {

    private final ObjectMapper objectMapper;
    private final ProcessamentoPagamentoService service;

    public PagamentoListener(ObjectMapper objectMapper, ProcessamentoPagamentoService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = Topicos.PEDIDOS_CRIADOS, concurrency = "3")
    public void aoReceber(String payload) {
        service.processar(ler(payload));
    }

    private PedidoCriadoEvento ler(String payload) {
        try {
            var evento = objectMapper.readValue(payload, PedidoCriadoEvento.class);
            if (evento.eventoId() == null || evento.pedidoId() == null || evento.valorTotal() == null) {
                throw new EventoInvalidoException("Evento sem campos obrigatórios: " + payload, null);
            }
            return evento;
        } catch (JsonProcessingException e) {
            throw new EventoInvalidoException("Evento ilegível: " + payload, e);
        }
    }
}
