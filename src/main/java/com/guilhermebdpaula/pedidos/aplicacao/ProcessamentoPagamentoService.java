package com.guilhermebdpaula.pedidos.aplicacao;

import com.guilhermebdpaula.pedidos.dominio.PedidoCriadoEvento;
import com.guilhermebdpaula.pedidos.dominio.PedidoRepository;
import com.guilhermebdpaula.pedidos.dominio.StatusHistorico;
import com.guilhermebdpaula.pedidos.dominio.StatusHistoricoRepository;
import com.guilhermebdpaula.pedidos.infra.cache.CacheConfig;
import com.guilhermebdpaula.pedidos.infra.kafka.EventoProcessado;
import com.guilhermebdpaula.pedidos.infra.kafka.EventoProcessadoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcessamentoPagamentoService {

    private static final Logger log = LoggerFactory.getLogger(ProcessamentoPagamentoService.class);

    private final PedidoRepository pedidos;
    private final StatusHistoricoRepository historico;
    private final EventoProcessadoRepository processados;
    private final PagamentoProperties properties;

    public ProcessamentoPagamentoService(PedidoRepository pedidos,
                                         StatusHistoricoRepository historico,
                                         EventoProcessadoRepository processados,
                                         PagamentoProperties properties) {
        this.pedidos = pedidos;
        this.historico = historico;
        this.processados = processados;
        this.properties = properties;
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.PEDIDOS, key = "#evento.pedidoId()")
    public void processar(PedidoCriadoEvento evento) {
        if (processados.existsById(evento.eventoId())) {
            log.info("Evento {} já processado, ignorando", evento.eventoId());
            return;
        }

        var pedido = pedidos.findById(evento.pedidoId())
                .orElseThrow(() -> new PedidoNaoEncontradoException(evento.pedidoId()));

        if (pedido.getValorTotal().compareTo(properties.limiteAprovacao()) <= 0) {
            pedido.confirmar();
        } else {
            pedido.recusar();
        }

        historico.save(new StatusHistorico(pedido.getId(), pedido.getStatus(), evento.eventoId()));
        processados.saveAndFlush(new EventoProcessado(evento.eventoId()));
        log.info("Pedido {} -> {}", pedido.getId(), pedido.getStatus());
    }
}
