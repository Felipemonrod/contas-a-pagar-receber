package com.ifgoianomih.pessoa_service;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.ObjectMapper;

/**
 * Cenario: cadastro, consulta e exclusao logica de pessoas no
 * pessoa-service, incluindo os erros que a API deve devolver.
 *
 * Os casos de cadastro de fornecedor, documento duplicado e RN13 vieram do
 * ContaPagarIntegracaoTest do monolito; no microsservico eles pertencem a
 * este servico, que e o dono do cadastro de pessoas.
 *
 * Tambem confere o contrato lido pelo conta-pagar-service (id, nome,
 * documento, ativo e papeis como lista de codigos): se este formato mudar,
 * o Feign do outro lado deixa de entender a resposta.
 */
@SpringBootTest
@Transactional
@DisplayName("Cadastro de pessoas")
class PessoaCadastroTest {

    @Autowired private WebApplicationContext contexto;
    @Autowired private ObjectMapper json;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    private Long cadastrar(String corpo) throws Exception {
        String resposta = mvc.perform(post("/api/pessoas")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(resposta).get("id").asLong();
    }

    @Test
    @DisplayName("cadastra fornecedor com telefones e endereco (201)")
    void cadastrarFornecedorComTelefonesEEndereco() throws Exception {
        String corpo = """
                {
                  "nome": "PC Greensoft Informatica Ltda",
                  "documento": "60.537.659/0007-11",
                  "papeis": ["FORNECEDOR"],
                  "telefones": [{ "numero": "(11) 5585-4975", "ramal": "201" }],
                  "enderecos": [{ "logradouro": "Av. Paulista", "numero": "1439",
                                  "cidade": "Sao Paulo", "uf": "SP", "principal": true }]
                }
                """;

        mvc.perform(post("/api/pessoas")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.papeis", hasSize(1)))
                .andExpect(jsonPath("$.telefones", hasSize(1)))
                .andExpect(jsonPath("$.enderecos[0].cidade", is("Sao Paulo")))
                .andExpect(jsonPath("$.ativo", is(true)));
    }

    @Test
    @DisplayName("documento duplicado e recusado com 422 REGRA_NEGOCIO")
    void documentoDuplicadoRecusado() throws Exception {
        cadastrar("""
                { "nome": "PC Cliente Puro SA", "documento": "60.222.222/0001-22",
                  "papeis": ["CLIENTE"] }
                """);

        mvc.perform(post("/api/pessoas")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "nome": "PC Outra Empresa", "documento": "60.222.222/0001-22",
                                  "papeis": ["CLIENTE"] }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro", is("REGRA_NEGOCIO")))
                .andExpect(jsonPath("$.mensagem", containsString("60.222.222/0001-22")));
    }

    @Test
    @DisplayName("alterar para o documento de outra pessoa e recusado com 422")
    void alterarParaDocumentoDeOutraPessoa() throws Exception {
        cadastrar("""
                { "nome": "PC Primeira Ltda", "documento": "60.333.333/0001-33",
                  "papeis": ["FORNECEDOR"] }
                """);
        Long segunda = cadastrar("""
                { "nome": "PC Segunda Ltda", "documento": "60.444.444/0001-44",
                  "papeis": ["FORNECEDOR"] }
                """);

        mvc.perform(put("/api/pessoas/{id}", segunda)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "nome": "PC Segunda Ltda", "documento": "60.333.333/0001-33",
                                  "papeis": ["FORNECEDOR"] }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro", is("REGRA_NEGOCIO")));
    }

    @Test
    @DisplayName("corpo vazio resulta em 400 VALIDACAO listando nome, documento e papeis")
    void corpoVazioResultaEmValidacao() throws Exception {
        mvc.perform(post("/api/pessoas")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro", is("VALIDACAO")))
                .andExpect(jsonPath("$.campos", hasSize(3)))
                .andExpect(jsonPath("$.campos[*].campo",
                        containsInAnyOrder("nome", "documento", "papeis")));
    }

    @Test
    @DisplayName("papel desconhecido e recusado com 422")
    void papelInvalido() throws Exception {
        mvc.perform(post("/api/pessoas")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "nome": "PC Papel Errado", "documento": "60.555.555/0001-55",
                                  "papeis": ["SOCIO"] }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("Papel invalido")));
    }

    @Test
    @DisplayName("consultar pessoa inexistente resulta em 404 NAO_ENCONTRADO")
    void consultarPessoaInexistente() throws Exception {
        mvc.perform(get("/api/pessoas/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro", is("NAO_ENCONTRADO")));
    }

    @Test
    @DisplayName("alterar ou inativar pessoa inexistente tambem resulta em 404")
    void alterarOuInativarPessoaInexistente() throws Exception {
        mvc.perform(put("/api/pessoas/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "nome": "Ninguem", "documento": "60.666.666/0001-66",
                                  "papeis": ["CLIENTE"] }
                                """))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/pessoas/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RN13 - excluir pessoa apenas a inativa, e ela continua consultavel")
    void rn13ExclusaoLogica() throws Exception {
        Long id = cadastrar("""
                { "nome": "PC Cliente Inativado SA", "documento": "60.777.777/0001-77",
                  "papeis": ["CLIENTE"] }
                """);

        mvc.perform(delete("/api/pessoas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo", is(false)));

        mvc.perform(get("/api/pessoas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome", is("PC Cliente Inativado SA")))
                .andExpect(jsonPath("$.ativo", is(false)));
    }

    @Test
    @DisplayName("contrato com o conta-pagar-service: GET por id traz id, nome, documento, ativo e papeis")
    void contratoLidoPeloContaPagarService() throws Exception {
        Long id = cadastrar("""
                { "nome": "PC Fornecedor Contrato Ltda", "documento": "60.888.888/0001-88",
                  "papeis": ["CLIENTE", "FORNECEDOR"] }
                """);

        mvc.perform(get("/api/pessoas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id.intValue())))
                .andExpect(jsonPath("$.nome", is("PC Fornecedor Contrato Ltda")))
                .andExpect(jsonPath("$.documento", is("60.888.888/0001-88")))
                .andExpect(jsonPath("$.ativo", is(true)))
                .andExpect(jsonPath("$.papeis", containsInAnyOrder("CLIENTE", "FORNECEDOR")));
    }
}
