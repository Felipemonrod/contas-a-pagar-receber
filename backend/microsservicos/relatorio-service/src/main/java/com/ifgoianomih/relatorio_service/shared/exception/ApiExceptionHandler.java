package com.ifgoianomih.relatorio_service.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.resilience4j.bulkhead.BulkheadFullException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(BulkheadFullException.class)
    public ResponseEntity<ErroResposta> semVaga(BulkheadFullException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ErroResposta.de(503, "SERVICO_OCUPADO",
                "O servico esta gerando muitos relatorios ao mesmo tempo. Tente novamente em instantes."));
    }

    @ExceptionHandler(ServicoIndisponivelException.class)
    public ResponseEntity<ErroResposta> servicoIndisponivel(ServicoIndisponivelException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ErroResposta.de(503, "SERVICO_INDISPONIVEL", ex.getMessage()));
    }
}
