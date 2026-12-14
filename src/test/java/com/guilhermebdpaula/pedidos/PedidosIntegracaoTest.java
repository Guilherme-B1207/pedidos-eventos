package com.guilhermebdpaula.pedidos;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.guilhermebdpaula.pedidos.dominio.PedidoRepository;
import com.guilhermebdpaula.pedidos.dominio.StatusHistoricoRepository;
import com.guilhermebdpaula.pedidos.dominio.StatusPedido;
import com.guilhermebdpaula.pedidos.infra.kafka.EventoProcessadoRepository;
import com.guilhermebdpaula.pedidos.infra.kafka.Topicos;
import com.guilhermebdpaula.pedidos.infra.outbox.OutboxEvento;
import com.guilhermebdpaula.pedidos.infra.outbox.OutboxEventoRepository;
import com.guilhermebdpaula.pedidos.infra.outbox.OutboxPublicador;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// job da outbox desligado: os testes chamam publicarPendentes() quando precisam
@SpringBootTest(properties = "app.outbox.intervalo-ms=3600000")
@AutoConfigureMockMvc
@Import(ContainersConfig.class)
class PedidosIntegracaoTest {

    private static final Duration ESPERA = Duration.ofSeconds(20);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PedidoRepository pedidos;
    @Autowired StatusHistoricoRepository historico;
    @Autowired EventoProcessadoRepository processados;
    @Autowired OutboxEventoRepository outbox;
    @Autowired OutboxPublicador publicador;
    @Autowired KafkaTemplate<String, String> kafkaTemplate;
    @Autowired StringRedisTemplate redis;
    @Autowired KafkaConnectionDetails kafkaConnection;

    @Test
    void pedidoDentroDoLimiteEhConfirmadoPeloConsumidor() throws Exception {
        var id = criarPedido("Ana", "199.90");
        assertThat(statusNoBanco(id)).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);

        publicador.publicarPendentes();

        await().atMost(ESPERA).until(() -> statusNoBanco(id) == StatusPedido.CONFIRMADO);
        assertThat(historico.countByPedidoId(id)).isEqualTo(1);
        assertThat(outbox.findByAgregadoId(id)).allMatch(e -> e.getPublicadoEm() != null);
    }

    @Test
    void pedidoAcimaDoLimiteEhRecusado() throws Exception {
        var id = criarPedido("Bruno", "75000.00");

        publicador.publicarPendentes();

        await().atMost(ESPERA).until(() -> statusNoBanco(id) == StatusPedido.RECUSADO);
    }

    @Test
    void eventoDuplicadoEhProcessadoUmaVezSo() throws Exception {
        var id = criarPedido("Carla", "50.00");
        OutboxEvento evento = outbox.findByAgregadoId(id).getFirst();

        for (int i = 0; i < 3; i++) {
            kafkaTemplate.send(Topicos.PEDIDOS_CRIADOS, id.toString(), evento.getPayload()).get();
        }

        await().atMost(ESPERA).until(() -> statusNoBanco(id) == StatusPedido.CONFIRMADO);
        await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(6))
                .until(() -> historico.countByPedidoId(id) == 1);
        assertThat(processados.existsById(evento.getId())).isTrue();
    }

    @Test
    void consultaVemDoRedisEOCacheEhInvalidadoQuandoOStatusMuda() throws Exception {
        var id = criarPedido("Diego", "300.00");
        var chave = "pedidos::" + id;

        mvc.perform(get("/pedidos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_PAGAMENTO"));
        assertThat(redis.hasKey(chave)).isTrue();
        assertThat(redis.getExpire(chave)).isPositive();

        publicador.publicarPendentes();

        await().atMost(ESPERA).until(() -> !Boolean.TRUE.equals(redis.hasKey(chave)));
        mvc.perform(get("/pedidos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));
    }

    @Test
    void mensagemIlegivelVaiParaADlt() throws Exception {
        var lixo = "isto nao e json " + UUID.randomUUID();

        kafkaTemplate.send(Topicos.PEDIDOS_CRIADOS, "chave", lixo).get();

        try (var consumidor = consumidorDaDlt()) {
            consumidor.subscribe(List.of(Topicos.PEDIDOS_CRIADOS_DLT));
            await().atMost(ESPERA).until(() -> {
                for (var registro : consumidor.poll(Duration.ofMillis(500))) {
                    if (lixo.equals(registro.value())) {
                        return true;
                    }
                }
                return false;
            });
        }
    }

    @Test
    void validaEntradaEResponde404ParaPedidoInexistente() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cliente\":\"\",\"valorTotal\":-1}"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/pedidos/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists());
    }

    private UUID criarPedido(String cliente, String valor) throws Exception {
        var corpo = mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("cliente", cliente, "valorTotal", valor))))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(corpo).get("id").asText());
    }

    private StatusPedido statusNoBanco(UUID id) {
        return pedidos.findById(id).orElseThrow().getStatus();
    }

    private KafkaConsumer<String, String> consumidorDaDlt() {
        return new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", kafkaConnection.getBootstrapServers()),
                ConsumerConfig.GROUP_ID_CONFIG, "teste-dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
    }
}
