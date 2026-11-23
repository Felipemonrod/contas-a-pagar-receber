package com.ifgoianomih.relatorio_service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.ifgoianomih.relatorio_service.response.TituloResponse;

import tools.jackson.databind.json.JsonMapper;

/**
 * Confere que o espelho TituloResponse le o JSON real dos dois servicos.
 * O ponto delicado: o total quitado se chama "totalPago" no
 * conta-pagar-service e "totalRecebido" no conta-receber-service.
 */
@SpringBootTest(properties = "eureka.client.enabled=false")
class TituloResponseJsonTest {

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void leJsonDeContaPagar() {
        String json = """
                {"id":1,"numeroTitulo":"NF-1","pessoaId":7,"pessoaNome":"Fornecedor","tipoTitulo":"NF",
                 "situacao":"PARCIAL","valor":100.00,"totalPago":40.00,"saldoDevedor":60.00,
                 "emissao":"2026-01-01","vencimento":"2026-01-10","desconto":0,"observacao":null,
                 "rateios":[{"planoContaId":3,"categoria":"21.03 - Energia Eletrica","valor":100.00}],
                 "pagamentos":[{"id":1,"dataPagamento":"2026-01-05","formaPagamento":"PIX","valorPago":40.00}]}
                """;

        TituloResponse t = jsonMapper.readValue(json, TituloResponse.class);

        assertThat(t.totalQuitado()).isEqualByComparingTo(new BigDecimal("40.00"));
        assertThat(t.saldoDevedor()).isEqualByComparingTo(new BigDecimal("60.00"));
        assertThat(t.vencimento()).isEqualTo(LocalDate.of(2026, 1, 10));
        assertThat(t.rateios()).hasSize(1);
        assertThat(t.rateios().get(0).categoria()).isEqualTo("21.03 - Energia Eletrica");
    }

    @Test
    void leJsonDeContaReceber() {
        String json = """
                {"id":2,"numeroTitulo":"DUP-9","pessoaId":8,"pessoaNome":"Cliente","tipoTitulo":"DUP",
                 "situacao":"ABERTA","valor":250.00,"totalRecebido":50.00,"saldoDevedor":200.00,
                 "vencimento":"2026-02-15",
                 "rateios":[{"planoContaId":4,"categoria":"11.01 - Vendas","valor":250.00}],
                 "recebimentos":[]}
                """;

        TituloResponse t = jsonMapper.readValue(json, TituloResponse.class);

        assertThat(t.totalQuitado()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(t.situacao()).isEqualTo("ABERTA");
        assertThat(t.pessoaNome()).isEqualTo("Cliente");
    }
}
