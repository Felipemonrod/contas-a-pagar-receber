# Microsserviços — Projeto CPR

Versão da aplicação decomposta em microsserviços (segunda entrega). As regras de negócio, as rotas `/api/...` e o formato JSON são os mesmos do monolito em [`../monolito/`](../monolito/); o que muda é a arquitetura.

Documentação completa: [`../docs/DOCUMENTACAO.md`](../docs/DOCUMENTACAO.md) (itens 9, 10, 13 e 18) e diagramas em [`../docs/DIAGRAMAS.md`](../docs/DIAGRAMAS.md), parte 2.

## Serviços

| Serviço | Porta | Responsabilidade | Banco | Chama |
|---|---|---|---|---|
| [naming-server](naming-server/) | 9000 | Registro e descoberta (Eureka) | — | — |
| [api-gateway](api-gateway/) | 9500 | Ponto único de entrada, rotas, CORS, `X-Correlation-Id` | — | todos |
| [pessoa-service](pessoa-service/) | 8000 | Clientes e fornecedores | `pessoa_service` | — |
| [plano-conta-service](plano-conta-service/) | 8100 | Plano de contas e lançamentos contábeis | `plano_conta_service` | — |
| [conta-pagar-service](conta-pagar-service/) | 8200 | Contas a pagar, pagamentos e despesas | `conta_pagar_service` | pessoa, plano-conta |
| [conta-receber-service](conta-receber-service/) | 8300 | Contas a receber, cheques, bancos, cartórios | `conta_receber_service` | pessoa, plano-conta |
| [relatorio-service](relatorio-service/) | 8400 | Relatórios financeiros | sem banco | conta-pagar, conta-receber |

Cada pasta é um projeto Maven independente, com o próprio `mvnw` e um README que descreve as suas rotas.

## Pré-requisitos

- Java 21
- Docker (para o MySQL)

## Como executar

**1. Banco de dados.** Na pasta `backend/`:

```sh
docker compose up -d
```

Sobe o MySQL 8.4 na porta **3307** do computador. Na primeira subida, o script [`../docker/mysql-init/`](../docker/mysql-init/) cria um banco para cada serviço (além do `cpr`, do monolito). As tabelas são criadas pelo Flyway de cada serviço quando ele sobe.

**2. Serviços.** Na pasta `backend/microsservicos/`, pelo PowerShell:

```powershell
.\subir-microsservicos.ps1
```

O script abre uma janela para cada serviço, na ordem certa. Para subir manualmente, rode `mvnw.cmd spring-boot:run` na pasta de cada um, **nesta ordem**:

1. `naming-server` — os outros precisam dele para se registrar;
2. `pessoa-service`, `plano-conta-service`, `conta-pagar-service`, `conta-receber-service`, `relatorio-service` — em qualquer ordem;
3. `api-gateway`.

**3. Conferir.** Abra o painel do Eureka em <http://localhost:9000> e espere os seis serviços aparecerem. Logo depois de subir, as primeiras chamadas podem responder 503 por alguns segundos, até o gateway enxergar os serviços.

**4. Usar.** Todas as chamadas vão para o gateway: `http://localhost:9500/api/...`. O front-end já aponta para esse endereço; a coleção do Postman é [`../docs/Projeto-CPR-microsservicos.postman_collection.json`](../docs/Projeto-CPR-microsservicos.postman_collection.json).

Para parar, feche as janelas (ou `Ctrl+C` em cada uma).

## Testes

Cada serviço tem a sua suíte e roda sem precisar dos outros nem do MySQL (H2 em memória, chamadas a outros serviços simuladas):

```sh
cd pessoa-service
mvnw.cmd test
```

Resultado da última execução: 145 testes, todos passando. Detalhes em [`../docs/evidencias/testes.md`](../docs/evidencias/testes.md).

## Acompanhamento (Actuator)

O Actuator não passa pelo gateway; acesse direto na porta de cada serviço.

| Endereço | O que mostra |
|---|---|
| `http://localhost:<porta>/actuator/health` | Saúde do serviço, do banco e dos circuitos |
| `http://localhost:8200/actuator/circuitbreakers` | Estado dos circuitos do conta-pagar (CLOSED, OPEN, HALF_OPEN) |
| `http://localhost:8200/actuator/retries` | Configuração e eventos do Retry |
| `http://localhost:8200/actuator/ratelimiters` | Limitadores de inserção |
| `http://localhost:8200/actuator/bulkheads` | Limitadores de consultas simultâneas |
| `http://localhost:9000/eureka/apps` | Serviços registrados (com `Accept: application/json`) |

O mesmo vale para o conta-receber (8300) e o relatório (8400).

Para seguir uma requisição entre os serviços, pegue o cabeçalho `X-Correlation-Id` da resposta e procure esse valor nos logs: cada linha de log sai com o id entre colchetes.

## Recriar os bancos do zero

Na pasta `backend/`:

```sh
docker compose down -v
docker compose up -d
```

Isso apaga todos os dados, inclusive os do monolito, e recria os bancos vazios. A coleção do Postman foi escrita para rodar com o banco zerado.
