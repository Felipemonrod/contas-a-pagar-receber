# api-gateway

Ponto único de entrada da aplicação (Spring Cloud Gateway, Aulas 11 e 12).

| | |
|---|---|
| Porta | 9500 |
| Banco | nenhum |
| Endereço da API | `http://localhost:9500/api/...` |

## Rotas

Declaradas em `configuration/ApiGatewayConfiguration.java`, com `RouteLocator` e `lb://` (balanceamento pelo Eureka), como na Aula 12:

| Caminho | Serviço |
|---|---|
| `/api/pessoas/**` | pessoa-service |
| `/api/plano-contas/**`, `/api/lancamentos/**` | plano-conta-service |
| `/api/contas-pagar/**`, `/api/despesas/**` | conta-pagar-service |
| `/api/contas-receber/**`, `/api/cheques/**`, `/api/bancos/**`, `/api/agencias/**`, `/api/contas-correntes/**`, `/api/cartorios/**`, `/api/remessas-cartorio/**` | conta-receber-service |
| `/api/relatorios/**` | relatorio-service |

Os caminhos são os mesmos do monolito: o front-end e a coleção do Postman só trocam a porta.

## Outras responsabilidades

- **CORS.** Liberado aqui, uma única vez, para o front-end (portas 5173 e 3000). Os serviços não configuram CORS; se configurassem, o navegador receberia o cabeçalho duplicado e recusaria a resposta.
- **Identificador de correlação.** O filtro `filter/CorrelationIdFilter` gera um `X-Correlation-Id` para cada requisição (ou mantém o que o cliente mandou), envia ao serviço de destino e devolve na resposta. Com ele se acompanha uma requisição pelos logs de todos os serviços.

## Ordem de subida

Deve ser o **último** a subir, depois do `naming-server` e dos serviços.

```sh
mvnw.cmd spring-boot:run
```
