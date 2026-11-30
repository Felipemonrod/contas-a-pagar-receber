package com.ifgoianomih.conta_pagar_service.shared.exception;

public class NegocioException extends RuntimeException {
    public NegocioException(String mensagem) {
        super(mensagem);
    }
}
