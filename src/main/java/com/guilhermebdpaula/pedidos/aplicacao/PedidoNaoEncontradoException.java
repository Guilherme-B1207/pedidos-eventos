package com.guilhermebdpaula.pedidos.aplicacao;

import java.util.UUID;

public class PedidoNaoEncontradoException extends RuntimeException {

    public PedidoNaoEncontradoException(UUID id) {
        super("Pedido " + id + " não encontrado");
    }
}
