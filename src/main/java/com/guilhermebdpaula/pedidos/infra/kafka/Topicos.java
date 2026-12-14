package com.guilhermebdpaula.pedidos.infra.kafka;

public final class Topicos {

    public static final String PEDIDOS_CRIADOS = "pedidos.criados";
    public static final String PEDIDOS_CRIADOS_DLT = PEDIDOS_CRIADOS + ".DLT";

    private Topicos() {
    }
}
