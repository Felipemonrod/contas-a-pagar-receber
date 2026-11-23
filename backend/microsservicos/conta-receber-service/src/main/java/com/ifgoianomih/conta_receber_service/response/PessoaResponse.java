package com.ifgoianomih.conta_receber_service.response;

import java.util.List;

/**
 * Espelho da resposta do pessoa-service (GET /api/pessoas/{id}).
 *
 * Mesmo papel da classe Cambio no pacote response do book-service
 * (Aula 10): o JSON que vem do outro servico e convertido neste objeto.
 * So os campos que este servico usa estao aqui; os demais campos do JSON
 * sao ignorados.
 *
 * Os nomes sao os mesmos do pessoa-service (documento = CPF/CNPJ, o "CGC"
 * do livro), senao o Jackson nao encontra o campo.
 */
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
