package com.ifgoianomih.relatorio_service.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Espelho de um titulo devolvido pelo conta-pagar-service
 * (ContaPagarResponse) ou pelo conta-receber-service (ContaReceberResponse).
 *
 * Mesmo papel da classe Cambio no pacote response do book-service
 * (Aula 10): o JSON que vem do outro servico e convertido neste objeto.
 * So os campos que os relatorios usam estao aqui; os demais campos do JSON
 * (emissao, pagamentos, recebimentos...) sao ignorados.
 *
 * As duas respostas tem a mesma forma, com uma unica diferenca de nome: o
 * total ja quitado se chama "totalPago" no lado a pagar e "totalRecebido"
 * no lado a receber. O @JsonAlias aceita os dois nomes no mesmo campo,
 * assim um so record serve para os dois servicos.
 */
public record TituloResponse(
        Long id,
        String numeroTitulo,
        Long pessoaId,
        String pessoaNome,
        String situacao,
        BigDecimal valor,
        @JsonAlias({"totalPago", "totalRecebido"}) BigDecimal totalQuitado,
        BigDecimal saldoDevedor,
        LocalDate vencimento,
        List<RateioResponse> rateios) {

    /** Rateio do titulo; categoria vem como "codigo - descricao". */
    public record RateioResponse(Long planoContaId, String categoria, BigDecimal valor) {}
}
