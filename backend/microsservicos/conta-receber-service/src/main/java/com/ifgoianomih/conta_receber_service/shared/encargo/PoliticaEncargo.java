package com.ifgoianomih.conta_receber_service.shared.encargo;

import java.time.LocalDate;

public interface PoliticaEncargo {

    Encargos calcular(TituloQuitavel titulo, LocalDate dataQuitacao);
}
