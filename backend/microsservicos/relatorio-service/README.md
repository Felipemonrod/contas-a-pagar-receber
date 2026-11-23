# relatorio-service

Relatórios financeiros: resumo do período, totais por categoria e inadimplência.

| | |
|---|---|
| Porta | 8400 |
| Banco | **nenhum** |
| Depende de | conta-pagar-service, conta-receber-service |

## Rotas

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/relatorios/resumo?de=&ate=` | Posição de pagar e receber no período, saldo projetado e realizado |
| GET | `/api/relatorios/por-categoria?de=&ate=` | Totais por categoria do plano de contas, a partir dos rateios |
| GET | `/api/relatorios/inadimplencia` | Títulos vencidos em aberto, com dias de atraso |

O JSON de saída é o mesmo do monolito.

## Como funciona

Este serviço não guarda dados. A cada pedido, consulta os títulos nos serviços donos:

| Chama | Rota |
|---|---|
| conta-pagar-service | `GET /api/contas-pagar?de=&ate=` |
| conta-receber-service | `GET /api/contas-receber?de=&ate=` |

A comunicação é síncrona (OpenFeign + Eureka), porque a disciplina trabalhou a comunicação por REST. A consequência é que o relatório reflete o estado dos títulos no momento da consulta, e depende dos dois serviços estarem no ar.

**Se um dos dois estiver fora**, depois das tentativas do Retry (ou na hora, se o circuito já estiver aberto), o relatório é **recusado** com 503 `SERVICO_INDISPONIVEL`, dizendo qual serviço falhou. A decisão foi não devolver um relatório parcial: um saldo calculado só com as contas a pagar seria um número falso.

Títulos com situação **CANCELADA** ficam fora do resumo e dos totais por categoria. No monolito eles eram somados; o defeito foi corrigido aqui.

## Proteções

- **Bulkhead** `consulta` nos três relatórios: no máximo 5 executando ao mesmo tempo; acima disso, 503 `SERVICO_OCUPADO`.
- Timeout de leitura de 5 s nas chamadas aos outros serviços (as listagens podem ser maiores que as consultas por id).

## Executar e testar

```sh
mvnw.cmd spring-boot:run
mvnw.cmd test              # 8 testes, sem os outros serviços
```
