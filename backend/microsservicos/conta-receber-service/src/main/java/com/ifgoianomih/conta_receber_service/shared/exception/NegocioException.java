package com.ifgoianomih.conta_receber_service.shared.exception;

/** Violacao de uma regra de negocio. Traduzida para HTTP 422. */
public class NegocioException extends RuntimeException {
    public NegocioException(String mensagem) {
        super(mensagem);
    }
}
