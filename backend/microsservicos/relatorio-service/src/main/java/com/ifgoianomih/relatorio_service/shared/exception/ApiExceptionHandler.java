package com.ifgoianomih.relatorio_service.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.resilience4j.bulkhead.BulkheadFullException;

/**
 * Traducao central de excecoes para respostas HTTP.
 *
 * Este servico so faz consultas e nao tem banco, entao os casos possiveis
 * sao poucos: falta de vaga no Bulkhead e servico de origem indisponivel.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Bulkhead (Aula 14): ja ha relatorios demais executando ao mesmo tempo.
     */
    @ExceptionHandler(BulkheadFullException.class)
    public ResponseEntity<ErroResposta> semVaga(BulkheadFullException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ErroResposta.de(503, "SERVICO_OCUPADO",
                "O servico esta gerando muitos relatorios ao mesmo tempo. Tente novamente em instantes."));
    }

    /**
     * Um servico de origem dos dados nao respondeu (fallback do Retry /
     * Circuit Breaker). 503 indica falha temporaria, nao erro do pedido.
     * A mensagem diz qual servico esta fora.
     */
    @ExceptionHandler(ServicoIndisponivelException.class)
    public ResponseEntity<ErroResposta> servicoIndisponivel(ServicoIndisponivelException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ErroResposta.de(503, "SERVICO_INDISPONIVEL", ex.getMessage()));
    }
}
