package com.ifgoianomih.conta_receber_service.shared.exception;

/**
 * Outro microsservico nao respondeu (fora do ar, lento demais ou com o
 * circuito aberto). Traduzida para HTTP 503 (Service Unavailable).
 *
 * E diferente de NegocioException (422): aqui o pedido do usuario pode
 * estar correto, so nao foi possivel conferi-lo agora.
 */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
