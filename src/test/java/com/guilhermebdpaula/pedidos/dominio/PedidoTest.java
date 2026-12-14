package com.guilhermebdpaula.pedidos.dominio;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PedidoTest {

    @Test
    void nasceAguardandoPagamento() {
        var pedido = Pedido.criar("Ana", new BigDecimal("10.00"));

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);
        assertThat(pedido.getAtualizadoEm()).isEqualTo(pedido.getCriadoEm());
    }

    @Test
    void naoMudaDeStatusDuasVezes() {
        var pedido = Pedido.criar("Ana", new BigDecimal("10.00"));
        pedido.confirmar();

        assertThatThrownBy(pedido::recusar).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void recusaValorInvalido() {
        assertThatThrownBy(() -> Pedido.criar("Ana", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Pedido.criar(" ", BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
