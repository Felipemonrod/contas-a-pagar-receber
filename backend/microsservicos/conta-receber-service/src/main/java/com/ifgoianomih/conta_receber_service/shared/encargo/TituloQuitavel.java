package com.ifgoianomih.conta_receber_service.shared.encargo;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TituloQuitavel {

    BigDecimal getValor();

    LocalDate getVencimento();

    BigDecimal getDescontoDisponivel();

    LocalDate getValidadeDesconto();

    BigDecimal getAcrescimoDia();
}
