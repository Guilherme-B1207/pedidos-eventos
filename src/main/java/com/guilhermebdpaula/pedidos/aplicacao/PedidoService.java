package com.guilhermebdpaula.pedidos.aplicacao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.guilhermebdpaula.pedidos.dominio.Pedido;
import com.guilhermebdpaula.pedidos.dominio.PedidoCriadoEvento;
import com.guilhermebdpaula.pedidos.dominio.PedidoRepository;
import com.guilhermebdpaula.pedidos.infra.cache.CacheConfig;
import com.guilhermebdpaula.pedidos.infra.kafka.Topicos;
import com.guilhermebdpaula.pedidos.infra.outbox.OutboxEvento;
import com.guilhermebdpaula.pedidos.infra.outbox.OutboxEventoRepository;
import com.guilhermebdpaula.pedidos.web.PedidoResponse;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class PedidoService {

    private final PedidoRepository pedidos;
    private final OutboxEventoRepository outbox;
    private final ObjectMapper objectMapper;

    public PedidoService(PedidoRepository pedidos, OutboxEventoRepository outbox, ObjectMapper objectMapper) {
        this.pedidos = pedidos;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PedidoResponse criar(String cliente, BigDecimal valorTotal) {
        var pedido = pedidos.save(Pedido.criar(cliente, valorTotal));
        var evento = PedidoCriadoEvento.de(pedido);
        outbox.save(new OutboxEvento(evento.eventoId(), pedido.getId(), Topicos.PEDIDOS_CRIADOS, json(evento)));
        return PedidoResponse.de(pedido);
    }

    @Cacheable(cacheNames = CacheConfig.PEDIDOS, key = "#id")
    @Transactional(readOnly = true)
    public PedidoResponse buscar(UUID id) {
        return pedidos.findById(id)
                .map(PedidoResponse::de)
                .orElseThrow(() -> new PedidoNaoEncontradoException(id));
    }

    private String json(Object valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar evento", e);
        }
    }
}
