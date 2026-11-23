package com.ifgoianomih.relatorio_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microsservico de relatorios financeiros (resumo, por categoria e
 * inadimplencia).
 *
 * Nao tem banco de dados proprio: e um CONSUMIDOR dos dados que pertencem a
 * outros servicos. A cada consulta ele busca os titulos por REST (Feign,
 * pelo nome no Eureka) e faz a agregacao em memoria:
 *  - conta-pagar-service: titulos a pagar (GET /api/contas-pagar);
 *  - conta-receber-service: titulos a receber (GET /api/contas-receber).
 *
 * Por que nao ha mensageria (eventos) alimentando uma base de leitura
 * propria? O escopo da disciplina usa comunicacao sincrona REST. A
 * consequencia para a consistencia e simples e conveniente: o relatorio
 * reflete o estado dos servicos de origem no momento da consulta, sem
 * copia local que possa ficar desatualizada. O custo e depender de os dois
 * servicos estarem no ar (ver ContaPagarIntegracao e ContaReceberIntegracao).
 */
@SpringBootApplication
@EnableFeignClients
public class RelatorioServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RelatorioServiceApplication.class, args);
    }
}
