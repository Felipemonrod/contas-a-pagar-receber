# plano-conta-service

Plano de contas (categorias financeiras hierárquicas) e lançamentos contábeis de partida dobrada.

| | |
|---|---|
| Porta | 8100 |
| Banco | `plano_conta_service` (tabelas plano_conta, lancamento) |
| Depende de | nenhum serviço |
| É consultado por | conta-pagar-service e conta-receber-service (`GET /api/plano-contas/{id}`) |

## Rotas

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/plano-contas` | Árvore completa |
| GET | `/api/plano-contas/analiticas` | Só as contas que aceitam lançamento |
| GET | `/api/plano-contas/{id}` | Detalha a conta |
| POST | `/api/plano-contas` | Cria conta |
| PUT | `/api/plano-contas/{id}` | Altera |
| DELETE | `/api/plano-contas/{id}` | Exclui |
| GET | `/api/lancamentos?de=&ate=` | Lançamentos do período |
| GET | `/api/lancamentos/por-conta/{planoContaId}` | Razão de uma conta |
| GET | `/api/lancamentos/{id}` | Detalha o lançamento |
| POST | `/api/lancamentos` | Lança partida dobrada |
| DELETE | `/api/lancamentos/{id}` | Estorna (o registro é mantido) |

## Regras

- **RN01:** conta consolidada agrupa outras e não recebe lançamento nem rateio.
- **RN02:** código único; só conta consolidada pode ter subcontas; conta com subcontas não é excluída.
- **RN14:** lançamento tem conta de crédito e de débito diferentes, ambas analíticas; lançamento não se apaga, estorna-se.

**Limitação assumida.** No monolito, a chave estrangeira do rateio impedia excluir uma categoria usada em títulos. Os rateios agora estão nos bancos de contas a pagar e a receber, e este serviço não consulta os outros para não criar dependência circular. Os títulos guardam uma cópia do rótulo da categoria. A exclusão de conta com lançamentos continua bloqueada, porque os lançamentos estão neste mesmo banco.

## Proteções

- **RateLimiter** em criar conta e lançar: 20 a cada 10 s; acima disso, 429.

## Executar e testar

```sh
mvnw.cmd spring-boot:run
mvnw.cmd test              # 10 testes, sem MySQL
```
