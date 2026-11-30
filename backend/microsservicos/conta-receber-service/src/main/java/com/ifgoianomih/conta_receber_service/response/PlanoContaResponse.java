package com.ifgoianomih.conta_receber_service.response;

public record PlanoContaResponse(
        Long id,
        String codigo,
        String descricao,
        Boolean consolidada) {

    public boolean aceitaLancamento() {
        return Boolean.FALSE.equals(consolidada);
    }

    public String rotulo() {
        return codigo + " - " + descricao;
    }
}
