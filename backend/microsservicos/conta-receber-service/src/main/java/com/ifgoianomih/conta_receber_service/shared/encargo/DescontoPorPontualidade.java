package com.ifgoianomih.conta_receber_service.shared.encargo;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

@Component
public class DescontoPorPontualidade implements PoliticaEncargo {

    @Override
    public Encargos calcular(TituloQuitavel titulo, LocalDate dataQuitacao) {
        BigDecimal desconto = titulo.getDescontoDisponivel();
        LocalDate validade = titulo.getValidadeDesconto();

        boolean semDesconto = desconto == null || desconto.compareTo(BigDecimal.ZERO) <= 0;
        boolean foraDoPrazo = validade == null || dataQuitacao.isAfter(validade);

        if (semDesconto || foraDoPrazo) {
            return Encargos.NENHUM;
        }
        return Encargos.desconto(desconto);
    }
}
