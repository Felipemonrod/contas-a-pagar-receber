package com.ifgoianomih.relatorio_service;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.ifgoianomih.relatorio_service.integracao.ContaPagarIntegracao;
import com.ifgoianomih.relatorio_service.proxy.ContaPagarProxy;
import com.ifgoianomih.relatorio_service.proxy.ContaReceberProxy;

/**
 * Aqui as classes de integracao sao as REAIS (com Retry e Circuit Breaker);
 * so os clientes Feign sao simulados. Confere que, quando o servico de
 * origem falha, o Retry tenta de novo e o fallback vira 503 com a mensagem
 * dizendo qual servico esta fora.
 */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        // espera curta entre tentativas so para o teste nao demorar
        "resilience4j.retry.instances.conta-pagar-service.wait-duration=10ms",
        "resilience4j.retry.instances.conta-receber-service.wait-duration=10ms"
})
class IntegracaoFallbackTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private ContaPagarProxy contaPagarProxy;

    @MockitoBean
    private ContaReceberProxy contaReceberProxy;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void contaPagarForaDoArViraServicoIndisponivel() throws Exception {
        when(contaPagarProxy.listar(any(), any())).thenThrow(new RuntimeException("Connection refused"));
        when(contaReceberProxy.listar(any(), any())).thenReturn(List.of());

        mvc.perform(get("/api/relatorios/por-categoria?de=2026-01-01&ate=2026-01-31"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.erro").value("SERVICO_INDISPONIVEL"))
                .andExpect(jsonPath("$.mensagem").value(ContaPagarIntegracao.MENSAGEM_INDISPONIVEL))
                .andExpect(jsonPath("$.mensagem").value(containsString("conta-pagar-service")));

        // Retry: 3 tentativas antes de desistir
        verify(contaPagarProxy, times(3)).listar(any(), any());
    }
}
