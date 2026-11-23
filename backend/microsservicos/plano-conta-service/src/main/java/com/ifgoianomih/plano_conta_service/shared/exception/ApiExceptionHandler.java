package com.ifgoianomih.plano_conta_service.shared.exception;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.resilience4j.ratelimiter.RequestNotPermitted;

/**
 * Traducao central de excecoes para respostas HTTP.
 * Atende ao item "tratamento adequado de erros" do enunciado.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResposta> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroResposta.de(404, "NAO_ENCONTRADO", ex.getMessage()));
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<ErroResposta> regraDeNegocio(NegocioException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ErroResposta.de(422, "REGRA_NEGOCIO", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResposta> validacao(MethodArgumentNotValidException ex) {
        List<ErroResposta.CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new ErroResposta.CampoInvalido(e.getField(), e.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(new ErroResposta(
                OffsetDateTime.now(), 400, "VALIDACAO",
                "Um ou mais campos estao invalidos.", campos));
    }

    /**
     * RateLimiter (Aula 14): a cota de insercoes do ciclo acabou.
     * Funciona como o fallbackMethod do slide, mas centralizado aqui para
     * devolver o mesmo formato de erro (ErroResposta) que o front-end ja le.
     */
    @ExceptionHandler(RequestNotPermitted.class)
    public ResponseEntity<ErroResposta> limiteAtingido(RequestNotPermitted ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(ErroResposta.de(429, "LIMITE_REQUISICOES",
                "Muitas requisicoes em pouco tempo. Aguarde alguns segundos e tente novamente."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResposta> integridade(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroResposta.de(409, "CONFLITO",
                "Operacao viola uma restricao do banco de dados (duplicidade ou vinculo existente)."));
    }
}
