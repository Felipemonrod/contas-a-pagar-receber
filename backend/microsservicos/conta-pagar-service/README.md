# conta-pagar-service

Títulos a pagar, pagamentos (total ou parcial, com desconto e juros), rateio entre categorias e despesas previstas.

| | |
|---|---|
| Porta | 8200 |
| Banco | `conta_pagar_service` (conta_pagar, rateio_conta_pagar, pagamento, despesa e as tabelas de domínio) |
| Depende de | pessoa-service, plano-conta-service |
| É consultado por | relatorio-service (`GET /api/contas-pagar`) |

## Rotas

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/contas-pagar?situacao=&de=&ate=` | Consulta por situação e período de vencimento |
| GET | `/api/contas-pagar/{id}` | Detalha o título, com rateios e pagamentos |
| GET | `/api/contas-pagar/inadimplentes` | Títulos vencidos em aberto |
| POST | `/api/contas-pagar` | Lança título |
| PUT | `/api/contas-pagar/{id}` | Altera título sem pagamento |
| GET | `/api/contas-pagar/{id}/simulacao?data=` | Valor devido na data, sem gravar |
| POST | `/api/contas-pagar/{id}/pagamento` | Registra pagamento |
| DELETE | `/api/contas-pagar/{id}` | Cancela (o registro é mantido) |
| POST | `/api/contas-pagar/atualizar-vencidas` | Marca como VENCIDA os títulos em aberto já vencidos |
| GET | `/api/despesas` | Lista despesas previstas |
| GET | `/api/despesas/{id}` | Detalha |
| POST | `/api/despesas` | Cadastra previsão |
| PUT | `/api/despesas/{id}` | Altera |
| POST | `/api/despesas/{id}/gerar-titulo` | Converte a previsão em título com o valor real |
| DELETE | `/api/despesas/{id}` | Exclui previsão ainda não realizada |

## Comunicação com outros serviços

| Chama | Para quê | Como |
|---|---|---|
| `pessoa-service` — `GET /api/pessoas/{id}` | RN04: a pessoa existe, é fornecedora e está ativa | `proxy/PessoaProxy` via `integracao/PessoaIntegracao` |
| `plano-conta-service` — `GET /api/plano-contas/{id}` | RN01: a categoria do rateio ou da despesa é analítica | `proxy/PlanoContaProxy` via `integracao/PlanoContaIntegracao` |

As duas chamadas são feitas com **OpenFeign**, localizadas pelo Eureka e protegidas por:

- **timeout** de conexão 2 s e de leitura 3 s;
- **Retry**: 3 tentativas, espera de 500 ms dobrando a cada vez; não repete 404 nem chamada bloqueada pelo circuito;
- **Circuit Breaker**: janela de 10 chamadas, abre com 50% de falhas (mínimo 5), fica aberto 15 s;
- **fallback**: responde **503 `SERVICO_INDISPONIVEL`** com a mensagem do serviço que falhou. Nada é gravado.

No lançamento, o título guarda uma cópia do nome e do documento da pessoa e do rótulo da categoria, para a listagem não precisar consultar os outros serviços.

## Regras

RN01, RN03 (despesa vira título uma única vez), RN04, RN05 (desconto com validade e juros por atraso, padrão Strategy em `shared/encargo`), RN06, RN07, RN08, RN09 (pagamento parcial), RN10, RN11, RN12 (soma do rateio), RN13 (pessoa inativa). Também confere vencimento posterior à emissão no lançamento e na alteração.

## Proteções

- **RateLimiter** `insercao` em lançar título, registrar pagamento e cadastrar despesa: 20 a cada 10 s; acima disso, 429.
- **Bulkhead** `consulta` na consulta por período: 10 simultâneas; acima disso, 503 `SERVICO_OCUPADO`.

Estado em `http://localhost:8200/actuator/circuitbreakers`, `/retries`, `/ratelimiters`, `/bulkheads`.

## Executar e testar

```sh
mvnw.cmd spring-boot:run
mvnw.cmd test              # 91 testes, sem MySQL e sem os outros serviços
```

Os testes incluem a comunicação com os outros serviços, a indisponibilidade (503 sem gravar nada), o Retry e o Circuit Breaker reais (`ResilienciaPessoaIntegracaoTest`) e as operações duplicadas.
