package com.guilhermebdpaula.pedidos.web;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CriarPedidoRequest(
        @NotBlank @Size(max = 120) String cliente,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal valorTotal) {
}
