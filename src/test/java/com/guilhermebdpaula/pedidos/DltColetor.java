package com.guilhermebdpaula.pedidos;

import com.guilhermebdpaula.pedidos.infra.kafka.Topicos;
import org.springframework.kafka.annotation.KafkaListener;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class DltColetor {

    private final Queue<String> mensagens = new ConcurrentLinkedQueue<>();

    @KafkaListener(topics = Topicos.PEDIDOS_CRIADOS_DLT, groupId = "teste-dlt")
    void receber(String mensagem) {
        mensagens.add(mensagem);
    }

    public boolean recebeu(String mensagem) {
        return mensagens.contains(mensagem);
    }
}
