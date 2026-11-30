package com.ifgoianomih.contas_pagar.shared.encargo;

import java.time.LocalDate;

public interface PoliticaEncargo {

    Encargos calcular(TituloQuitavel titulo, LocalDate dataQuitacao);
}
