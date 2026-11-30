package com.ifgoianomih.conta_pagar_service.contapagar;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarResponse;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarResponse.PagamentoResponse;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarResponse.RateioResponse;

@Component
public class ContaPagarMapper {

    public ContaPagarResponse paraResposta(ContaPagar conta) {
        List<RateioResponse> rateios = conta.getRateios().stream()
                .map(r -> new RateioResponse(
                        r.getPlanoContaId(),
                        r.getCategoria(),
                        r.getValor()))
                .toList();

        List<PagamentoResponse> pagamentos = conta.getPagamentos().stream()
                .map(p -> new PagamentoResponse(
                        p.getId(),
                        p.getDataPagamento(),
                        p.getFormaPagamento().getCodigo(),
                        p.getValorPago(),
                        p.getDescontoAplicado(),
                        p.getAcrescimoAplicado()))
                .toList();

        return new ContaPagarResponse(
                conta.getId(),
                conta.getNumeroTitulo(),
                conta.getPessoaId(),
                conta.getPessoaNome(),
                conta.getTipoTitulo().getCodigo(),
                conta.getSituacao().getCodigo(),
                conta.getValor(),
                conta.totalPago(),
                conta.saldoDevedor(),
                conta.getEmissao(),
                conta.getVencimento(),
                conta.getDesconto(),
                conta.getValidadeDesconto(),
                conta.getAcrescimoDia(),
                conta.getObservacao(),
                rateios,
                pagamentos);
    }

    public List<ContaPagarResponse> paraResposta(List<ContaPagar> contas) {
        return contas.stream().map(this::paraResposta).toList();
    }

    public static BigDecimal ouZero(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }
}
