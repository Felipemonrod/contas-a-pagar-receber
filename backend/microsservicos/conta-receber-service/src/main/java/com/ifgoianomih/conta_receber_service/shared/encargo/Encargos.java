package com.ifgoianomih.conta_receber_service.shared.encargo;

import java.math.BigDecimal;

public record Encargos(BigDecimal desconto, BigDecimal acrescimo) {

    public static final Encargos NENHUM = new Encargos(BigDecimal.ZERO, BigDecimal.ZERO);

    public static Encargos desconto(BigDecimal valor) {
        return new Encargos(valor, BigDecimal.ZERO);
    }

    public static Encargos acrescimo(BigDecimal valor) {
        return new Encargos(BigDecimal.ZERO, valor);
    }

    public Encargos somar(Encargos outro) {
        return new Encargos(
                this.desconto.add(outro.desconto),
                this.acrescimo.add(outro.acrescimo));
    }

    public BigDecimal aplicarSobre(BigDecimal valorBase) {
        return valorBase.subtract(desconto).add(acrescimo);
    }
}
