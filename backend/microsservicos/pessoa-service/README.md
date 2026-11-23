# pessoa-service

Clientes e fornecedores. Cliente e fornecedor do livro foram unificados em **pessoa**, com papéis que podem coexistir.

| | |
|---|---|
| Porta | 8000 |
| Banco | `pessoa_service` (tabelas pessoa, papel, pessoa_papel, endereco, telefone, cidade) |
| Depende de | nenhum serviço |
| É consultado por | conta-pagar-service e conta-receber-service (`GET /api/pessoas/{id}`) |

## Rotas

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/pessoas?nome=&papel=` | Lista, filtrando por nome e/ou papel (CLIENTE, FORNECEDOR) |
| GET | `/api/pessoas/{id}` | Detalha a pessoa |
| POST | `/api/pessoas` | Cadastra |
| PUT | `/api/pessoas/{id}` | Altera |
| DELETE | `/api/pessoas/{id}` | Inativa (exclusão lógica) |

A resposta de `GET /api/pessoas/{id}` é o contrato usado pelos outros serviços: eles leem `id`, `nome`, `documento` (CPF ou CNPJ), `ativo` e `papeis`.

## Regras

- O documento é único.
- Toda pessoa tem ao menos um papel: CLIENTE e/ou FORNECEDOR.
- **RN13:** pessoa não é excluída, é inativada; o histórico de títulos depende dela. Pessoa inativa não recebe títulos novos (regra conferida pelos serviços de contas).

## Proteções

- **RateLimiter** no cadastro (`POST`): no máximo 20 a cada 10 s; acima disso, 429 `LIMITE_REQUISICOES`.

## Executar e testar

```sh
mvnw.cmd spring-boot:run   # requer o MySQL do Docker e o naming-server
mvnw.cmd test              # 20 testes, sem MySQL
```
