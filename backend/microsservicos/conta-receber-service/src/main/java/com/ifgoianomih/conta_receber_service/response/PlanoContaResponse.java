package com.ifgoianomih.conta_receber_service.response;

/**
 * Espelho da resposta do plano-conta-service (GET /api/plano-contas/{id}).
 * Ver PessoaResponse.
 */
public record PlanoContaResponse(
        Long id,
        String codigo,
        String descricao,
        Boolean consolidada) {

    /** RN01: conta consolidada agrupa outras e nao aceita lancamento. */
    public boolean aceitaLancamento() {
        return Boolean.FALSE.equals(consolidada);
    }

    /** Mesmo texto que o monolito devolvia no campo "categoria". */
    public String rotulo() {
        return codigo + " - " + descricao;
    }
}
