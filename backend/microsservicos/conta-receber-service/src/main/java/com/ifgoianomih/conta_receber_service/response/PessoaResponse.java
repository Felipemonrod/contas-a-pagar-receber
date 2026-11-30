package com.ifgoianomih.conta_receber_service.response;

import java.util.List;

public record PessoaResponse(
        Long id,
        String nome,
        String documento,
        Boolean ativo,
        List<String> papeis) {

    public boolean temPapel(String codigo) {
        return papeis != null && papeis.contains(codigo);
    }
}
