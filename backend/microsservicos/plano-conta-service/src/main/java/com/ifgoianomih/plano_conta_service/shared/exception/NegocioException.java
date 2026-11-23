package com.ifgoianomih.plano_conta_service.shared.exception;

/** Violacao de uma regra de negocio. Traduzida para HTTP 422. */
public class NegocioException extends RuntimeException {
    public NegocioException(String mensagem) {
        super(mensagem);
    }
}
