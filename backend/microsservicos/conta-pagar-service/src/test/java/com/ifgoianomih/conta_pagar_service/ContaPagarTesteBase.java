package com.ifgoianomih.conta_pagar_service;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.ifgoianomih.conta_pagar_service.integracao.PessoaIntegracao;
import com.ifgoianomih.conta_pagar_service.integracao.PlanoContaIntegracao;
import com.ifgoianomih.conta_pagar_service.response.PessoaResponse;
import com.ifgoianomih.conta_pagar_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_pagar_service.shared.exception.RecursoNaoEncontradoException;

import tools.jackson.databind.ObjectMapper;

/**
 * Base dos testes de integracao do conta-pagar-service.
 *
 * Pessoa e plano de contas moram em outros microsservicos. Aqui as duas
 * integracoes (PessoaIntegracao e PlanoContaIntegracao) sao substituidas
 * por mocks, que devolvem o mesmo que o pessoa-service e o
 * plano-conta-service devolveriam. Todo o resto - controller, service,
 * repositorio, JPA e H2 - e real.
 *
 * Como todas as classes filhas declaram os mesmos @MockitoBean, o Spring
 * reaproveita um unico contexto entre elas.
 *
 * Os mocks sao zerados depois de cada teste, por isso os retornos sao
 * configurados em @BeforeEach (e nao em @BeforeAll).
 *
 * Dados simulados (espelham o data.sql do monolito):
 *   pessoas: 1 Greensoft (FORNECEDOR), 2 Cliente Puro SA (CLIENTE),
 *            3 Fornecedor A Ltda, 4 Fornecedor B Ltda (FORNECEDOR);
 *            qualquer outro id -> 404 do pessoa-service.
 *   plano:   4 "21 PASSIVO CIRCULANTE" (consolidada),
 *            10 Energia Eletrica, 11 Agua, 13 Condominio (analiticas);
 *            qualquer outro id -> 404 do plano-conta-service.
 */
@SpringBootTest
public abstract class ContaPagarTesteBase {

    protected static final Long GREENSOFT = 1L;
    protected static final Long CLIENTE_PURO = 2L;
    protected static final Long FORNECEDOR_A = 3L;
    protected static final Long FORNECEDOR_B = 4L;

    @MockitoBean protected PessoaIntegracao pessoaIntegracao;
    @MockitoBean protected PlanoContaIntegracao planoContaIntegracao;

    @Autowired protected WebApplicationContext contexto;
    @Autowired protected ObjectMapper json;

    protected MockMvc mvc;

    @BeforeEach
    void prepararBase() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        simularPessoaService();
        simularPlanoContaService();
    }

    private void simularPessoaService() {
        // Primeiro a regra geral (id desconhecido -> 404), depois os
        // cadastros conhecidos, que tem precedencia.
        doAnswer(inv -> { throw new RecursoNaoEncontradoException("Pessoa", inv.getArgument(0)); })
                .when(pessoaIntegracao).buscar(anyLong());

        pessoa(GREENSOFT, "Greensoft Informatica Ltda", "33.537.659/0007-11", "FORNECEDOR");
        pessoa(CLIENTE_PURO, "Cliente Puro SA", "22.222.222/0001-22", "CLIENTE");
        pessoa(FORNECEDOR_A, "Fornecedor A Ltda", "80.111.111/0001-11", "FORNECEDOR");
        pessoa(FORNECEDOR_B, "Fornecedor B Ltda", "80.222.222/0001-22", "FORNECEDOR");
    }

    private void simularPlanoContaService() {
        doAnswer(inv -> { throw new RecursoNaoEncontradoException("Categoria", inv.getArgument(0)); })
                .when(planoContaIntegracao).buscar(anyLong());

        planoConta(4L, "21", "PASSIVO CIRCULANTE", true);
        planoConta(10L, "21.03", "Energia Eletrica", false);
        planoConta(11L, "21.04", "Agua", false);
        planoConta(13L, "21.06", "Condominio", false);
    }

    protected void pessoa(Long id, String nome, String documento, String... papeis) {
        doReturn(new PessoaResponse(id, nome, documento, true, List.of(papeis)))
                .when(pessoaIntegracao).buscar(id);
    }

    protected void planoConta(Long id, String codigo, String descricao, boolean consolidada) {
        doReturn(new PlanoContaResponse(id, codigo, descricao, consolidada))
                .when(planoContaIntegracao).buscar(id);
    }

    protected Long idDaResposta(String corpo) {
        return json.readTree(corpo).get("id").asLong();
    }
}
