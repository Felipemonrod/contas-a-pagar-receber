# conta-receber-service

Títulos a receber, recebimentos, cheques pré-datados, cadastro bancário (banco, agência, conta corrente), cartórios e remessas para protesto.

| | |
|---|---|
| Porta | 8300 |
| Banco | `conta_receber_service` (conta_receber, rateio_conta_receber, recebimento, banco, agencia, conta_corrente, cheque_pre_datado, cartorio, remessa_cartorio e as tabelas de domínio) |
| Depende de | pessoa-service, plano-conta-service |
| É consultado por | relatorio-service (`GET /api/contas-receber`) |

## Rotas

**Contas a receber**

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/contas-receber?situacao=&de=&ate=` | Consulta por situação e período |
| GET | `/api/contas-receber/{id}` | Detalha |
| GET | `/api/contas-receber/inadimplentes` | Vencidos em aberto |
| POST | `/api/contas-receber` | Lança título |
| PUT | `/api/contas-receber/{id}` | Altera título sem recebimento |
| GET | `/api/contas-receber/{id}/simulacao?data=` | Valor devido na data |
| POST | `/api/contas-receber/{id}/recebimento` | Registra recebimento |
| DELETE | `/api/contas-receber/{id}` | Cancela |
| POST | `/api/contas-receber/atualizar-vencidas` | Marca vencidos |

**Cheques pré-datados**

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/cheques` | Lista |
| GET | `/api/cheques/a-depositar` | Cheques cuja data de depósito chegou |
| GET | `/api/cheques/{id}` | Detalha |
| POST | `/api/cheques` | Cadastra |
| PUT | `/api/cheques/{id}` | Altera cheque ainda em carteira |
| POST | `/api/cheques/{id}/situacao` | Movimenta (depositado, compensado, devolvido) |
| DELETE | `/api/cheques/{id}` | Exclui cheque não movimentado |

**Bancos, agências e contas correntes:** `GET/POST /api/bancos`, `GET /api/bancos/selecao`, `GET/PUT/DELETE /api/bancos/{id}`; o mesmo para `/api/agencias`; `/api/contas-correntes` (com `GET /ativas` e `DELETE` que desativa).

**Cartórios e remessas:** `GET/POST /api/cartorios`, `GET/PUT/DELETE /api/cartorios/{id}`; `GET/POST /api/remessas-cartorio`, `GET /api/remessas-cartorio/{id}`, `POST /{id}/protesto`, `POST /{id}/baixa`.

## Comunicação com outros serviços

| Chama | Para quê |
|---|---|
| `pessoa-service` — `GET /api/pessoas/{id}` | RN04: o título a receber é de um cliente ativo; RN15: o emitente do cheque é cliente ativo |
| `plano-conta-service` — `GET /api/plano-contas/{id}` | RN01: categoria do rateio é analítica |

Mesmo mecanismo e mesma proteção do conta-pagar-service: OpenFeign + timeout + Retry + Circuit Breaker, com fallback **503 `SERVICO_INDISPONIVEL`** e nada gravado. O título guarda cópia do nome e do documento da pessoa e do rótulo da categoria; o cheque guarda cópia do nome do emitente.

## Regras

RN01, RN04, RN05 a RN12 (espelho de contas a pagar), RN13, **RN15** (cheque pré-datado: emitente cliente, depósito após a emissão, cheque compensado não muda mais, cheque movimentado não é alterado nem excluído) e **RN16** (só título vencido, com saldo e não cancelado vai a protesto; uma remessa por título; cartório precisa existir). Banco com agência e agência com conta não são excluídos.

## Proteções

- **RateLimiter** `insercao` em lançar título, registrar recebimento, cadastrar cheque e enviar remessa: 20 a cada 10 s; acima disso, 429.
- **Bulkhead** `consulta` na consulta por período: 10 simultâneas; acima disso, 503.

## Executar e testar

```sh
mvnw.cmd spring-boot:run
mvnw.cmd test              # 16 testes, sem MySQL e sem os outros serviços
```
