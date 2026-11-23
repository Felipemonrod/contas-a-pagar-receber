package com.ifgoianomih.conta_pagar_service.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagarRepository;
import com.ifgoianomih.conta_pagar_service.proxy.PessoaProxy;
import com.ifgoianomih.conta_pagar_service.response.PessoaResponse;
import com.ifgoianomih.conta_pagar_service.shared.exception.RecursoNaoEncontradoException;
import com.ifgoianomih.conta_pagar_service.shared.exception.ServicoIndisponivelException;

import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;

/**
 * Enunciado, secao 9: "indisponibilidade de um servico" - agora com o
 * Resilience4j DE VERDADE.
 *
 * Diferente dos outros testes, aqui a PessoaIntegracao e real (com o proxy
 * AOP do @Retry e do @CircuitBreaker). O que e simulado e so a interface
 * Feign PessoaProxy, ou seja, a chamada HTTP ao pessoa-service. Assim da
 * para provocar falhas de rede e contar quantas vezes o Feign foi chamado.
 *
 * Cenarios e resultados esperados:
 *  - falha de rede persistente: o Retry tenta 3 vezes (max-attempts=3) e o
 *    fallback lanca ServicoIndisponivelException (-> HTTP 503);
 *  - falha passageira: o Retry repete e a terceira tentativa da certo;
 *  - pessoa inexistente (404 do pessoa-service): NAO repete (1 chamada) e
 *    devolve RecursoNaoEncontradoException (-> HTTP 404);
 *  - falhas seguidas: o Circuit Breaker abre e a chamada seguinte falha na
 *    hora, sem nem chamar o pessoa-service.
 *
 * Configuracao sobrescrita SO nesta classe:
 *  - wait-duration do Retry em 10 ms (em producao 500 ms) para o teste
 *    nao ficar lento;
 *  - janela do Circuit Breaker com 4 chamadas, para abrir rapido, e
 *    60 s aberto, para nao voltar a HALF_OPEN no meio do teste;
 *  - banco H2 proprio: este contexto e diferente do dos outros testes, e
 *    com o mesmo banco o create-drop apagaria os dados deles.
 * Os demais valores (max-attempts=3, ignore-exceptions) sao os de producao.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:conta_pagar_resiliencia;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "resilience4j.retry.instances.pessoa-service.wait-duration=10ms",
        "resilience4j.circuitbreaker.instances.pessoa-service.sliding-window-size=4",
        "resilience4j.circuitbreaker.instances.pessoa-service.minimum-number-of-calls=4",
        "resilience4j.circuitbreaker.instances.pessoa-service.wait-duration-in-open-state=60s",
        "resilience4j.circuitbreaker.instances.pessoa-service.automatic-transition-from-open-to-half-open-enabled=false"
})
@DisplayName("Resiliencia da integracao com o pessoa-service (Retry + Circuit Breaker reais)")
class ResilienciaPessoaIntegracaoTest {

    @MockitoBean private PessoaProxy pessoaProxy;

    @Autowired private PessoaIntegracao pessoaIntegracao;
    @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;
    @Autowired private RetryRegistry retryRegistry;
    @Autowired private ContaPagarRepository contaRepository;
    @Autowired private WebApplicationContext contexto;

    private CircuitBreaker circuito;

    @BeforeEach
    void preparar() {
        // O registro do Resilience4j e um singleton do contexto: sem o
        // reset, um teste que abriu o circuito contaminaria o seguinte.
        circuito = circuitBreakerRegistry.circuitBreaker("pessoa-service");
        circuito.reset();
    }

    // ------------------------------------------------------------- apoio

    private static Request requisicao() {
        return Request.create(Request.HttpMethod.GET, "/api/pessoas/1", Map.of(),
                null, StandardCharsets.UTF_8, null);
    }

    /** O que o Feign lanca quando nao consegue conectar (servico fora do ar). */
    private static RetryableException falhaDeRede() {
        return new RetryableException(-1, "Connection refused: pessoa-service",
                Request.HttpMethod.GET, (Long) null, requisicao());
    }

    /** O que o Feign lanca quando o pessoa-service responde 404. */
    private static FeignException.NotFound naoEncontrado() {
        return new FeignException.NotFound("[404] pessoa nao encontrada", requisicao(), null, Map.of());
    }

    private static PessoaResponse greensoft() {
        return new PessoaResponse(1L, "Greensoft Informatica Ltda", "33.537.659/0007-11",
                true, List.of("FORNECEDOR"));
    }

    // ----------------------------------------------------------- testes

    @Test
    @DisplayName("a configuracao de producao do Retry foi carregada (3 tentativas, 404 nao repete)")
    void configuracaoDoRetryCarregada() {
        var config = retryRegistry.retry("pessoa-service").getRetryConfig();

        assertThat(config.getMaxAttempts()).isEqualTo(3);
        assertThat(config.getExceptionPredicate().test(new RecursoNaoEncontradoException("Pessoa", 1L)))
                .as("RecursoNaoEncontradoException deve estar em ignore-exceptions")
                .isFalse();
    }

    @Test
    @DisplayName("falha de rede persistente: o Feign e chamado 3 vezes e o fallback lanca ServicoIndisponivelException")
    void falhaDeRedeEsgotaORetryECaiNoFallback() {
        when(pessoaProxy.buscar(1L)).thenThrow(falhaDeRede());

        assertThatThrownBy(() -> pessoaIntegracao.buscar(1L))
                .isInstanceOf(ServicoIndisponivelException.class)
                .hasMessageContaining("Nao foi possivel consultar o servico de pessoas");

        verify(pessoaProxy, times(3)).buscar(1L);
    }

    @Test
    @DisplayName("falha passageira: o Retry repete e a terceira tentativa devolve a pessoa")
    void falhaPassageiraSeRecuperaNoRetry() {
        when(pessoaProxy.buscar(1L))
                .thenThrow(falhaDeRede())
                .thenThrow(falhaDeRede())
                .thenReturn(greensoft());

        PessoaResponse pessoa = pessoaIntegracao.buscar(1L);

        assertThat(pessoa.nome()).isEqualTo("Greensoft Informatica Ltda");
        verify(pessoaProxy, times(3)).buscar(1L);
    }

    @Test
    @DisplayName("404 do pessoa-service: vira RecursoNaoEncontradoException e o Feign e chamado so 1 vez")
    void naoEncontradoNaoRepete() {
        when(pessoaProxy.buscar(99L)).thenThrow(naoEncontrado());

        assertThatThrownBy(() -> pessoaIntegracao.buscar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("Pessoa de id 99");

        verify(pessoaProxy, times(1)).buscar(99L);
    }

    @Test
    @DisplayName("404 nao conta como falha: varios 404 seguidos nao abrem o circuito")
    void naoEncontradoNaoAbreOCircuito() {
        when(pessoaProxy.buscar(99L)).thenThrow(naoEncontrado());

        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> pessoaIntegracao.buscar(99L))
                    .isInstanceOf(RecursoNaoEncontradoException.class);
        }

        assertThat(circuito.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        verify(pessoaProxy, times(10)).buscar(99L);
    }

    @Test
    @DisplayName("circuit breaker: com o pessoa-service sempre falhando o circuito abre e a chamada seguinte nem chega ao Feign")
    void circuitoAbreEBloqueiaAsChamadas() {
        when(pessoaProxy.buscar(anyLong())).thenThrow(falhaDeRede());

        // Chama ate o circuito abrir. Cada chamada pode registrar ate 3
        // falhas no circuito (uma por tentativa do Retry), por isso o
        // numero exato de chamadas nao e fixado - so o limite maximo.
        int chamadas = 0;
        while (circuito.getState() != CircuitBreaker.State.OPEN && chamadas < 10) {
            assertThatThrownBy(() -> pessoaIntegracao.buscar(1L))
                    .isInstanceOf(ServicoIndisponivelException.class);
            chamadas++;
        }
        assertThat(circuito.getState())
                .as("o circuito deveria abrir depois de %d chamadas", chamadas)
                .isEqualTo(CircuitBreaker.State.OPEN);

        clearInvocations(pessoaProxy);

        assertThatThrownBy(() -> pessoaIntegracao.buscar(1L))
                .isInstanceOf(ServicoIndisponivelException.class)
                .hasMessageContaining("temporariamente indisponivel");

        verify(pessoaProxy, never()).buscar(anyLong());
    }

    @Test
    @DisplayName("ponta a ponta: pessoa-service fora do ar faz o POST de titulo responder 503 sem gravar nada")
    void postDeTituloComPessoaServiceForaDoAr() throws Exception {
        when(pessoaProxy.buscar(anyLong())).thenThrow(falhaDeRede());
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto).build();

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "numeroTitulo": "RES-001", "pessoaId": 1, "tipoTitulo": "DUPLICATA",
                                  "valor": 100.00, "emissao": "2027-07-01", "vencimento": "2027-08-01" }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.erro", is("SERVICO_INDISPONIVEL")));

        verify(pessoaProxy, times(3)).buscar(1L);
        assertThat(contaRepository.existsByNumeroTitulo("RES-001")).isFalse();
    }
}
