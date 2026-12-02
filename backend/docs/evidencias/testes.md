# Evidencias dos testes

O documento tem duas partes:

- [Etapa 2 — Microsservicos](#etapa-2--microsservicos) (execucao de 23/11/2026)
- [Etapa 1 — Monolito](#etapa-1--monolito) (execucao de 19/10/2026)

Os numeros de testes JUnit foram contados pelos relatorios do Surefire
(`target/surefire-reports/*.xml`, um `<testcase>` por teste). Por esse mesmo
criterio, o monolito tem 85 testes.

---

# Etapa 2 — Microsservicos

## 1. Testes automatizados (JUnit) — `mvnw test` em cada servico

Cada servico tem a propria suite e roda sem depender dos outros: o banco e
um H2 em memoria, o Eureka fica desligado e as chamadas a outros servicos
sao simuladas com `@MockitoBean`.

| Servico | Testes | Falhas | Classes de teste |
|---|---:|---:|---|
| pessoa-service | 20 | 0 | PessoaCadastroTest (9), PessoaConsultaTest (5), DadosComerciaisFornecedorTest (5), contexto (1) |
| plano-conta-service | 10 | 0 | PlanoContaServiceIntegracaoTest (10) |
| conta-pagar-service | 91 | 0 | ContaPagarServiceTest (23), ContaPagarIntegracaoTest (13), AlteracaoTituloTest (8), ContaPagarTest (7), ResilienciaPessoaIntegracaoTest (7), ComunicacaoMicrosservicosTest (5), IndisponibilidadeServicoTest (3), OperacoesDuplicadasTest (3), encargos (21), contexto (1) |
| conta-receber-service | 16 | 0 | ContaReceberIntegracaoTest (16) |
| relatorio-service | 8 | 0 | RelatorioControllerTest (5), TituloResponseJsonTest (2), IntegracaoFallbackTest (1) |
| **Total** | **145** | **0** | |

`naming-server` e `api-gateway` nao tem regra de negocio; foram verificados
pela execucao integrada (secao 2).

### Testes exigidos pela secao 9 do enunciado

| Exigencia do enunciado | Onde esta | Cenario | Resultado esperado |
|---|---|---|---|
| Regras de negocio | ContaPagarServiceTest, ContaReceberIntegracaoTest, PlanoContaServiceIntegracaoTest, encargos | RN01 a RN16 com dados validos e invalidos | Regra violada responde 422 com a mensagem da regra |
| Controladores e endpoints | *IntegracaoTest de cada servico (MockMvc) | Requisicoes HTTP reais contra o controller | 200/201 nos casos validos; 400, 404, 422 nos invalidos |
| Integracao com o banco | Todos os *IntegracaoTest | Gravar e ler pelo JPA (H2 em modo MySQL) | Dados persistidos e relidos corretamente |
| Comunicacao entre microsservicos | ComunicacaoMicrosservicosTest | Lancar titulo consulta pessoa e categoria uma vez cada; listagem nao chama ninguem | Nome, documento e categoria copiados no titulo |
| Indisponibilidade de um servico | IndisponibilidadeServicoTest, ResilienciaPessoaIntegracaoTest, IntegracaoFallbackTest | pessoa-service ou plano-conta-service fora do ar | 503 SERVICO_INDISPONIVEL e nada gravado |
| Retry | ResilienciaPessoaIntegracaoTest | Falha de rede persistente; duas falhas e depois sucesso | 3 tentativas; com sucesso na 3a, devolve a pessoa |
| Circuit Breaker | ResilienciaPessoaIntegracaoTest | Falhas seguidas ate abrir o circuito | Proxima chamada falha na hora, sem chamar o outro servico |
| 404 nao e falha de comunicacao | ResilienciaPessoaIntegracaoTest | Pessoa inexistente, 10 vezes | 404, 1 chamada cada, circuito continua fechado |
| Situacoes de erro | Todas as suites | Recurso inexistente, regra violada, servico fora | 404, 422, 503 no formato padrao de erro |
| Entradas invalidas | *IntegracaoTest, PessoaCadastroTest | Corpo vazio, papel invalido, datas invertidas | 400 VALIDACAO com a lista de campos, ou 422 |
| Operacoes repetidas ou duplicadas | OperacoesDuplicadasTest, ContaReceberIntegracaoTest | Mesmo POST duas vezes; quitar duas vezes; gerar titulo duas vezes da mesma despesa | 1a aceita, 2a recusada com 422; so 1 registro gravado |

### Front-end — `npm test`

O front-end passou a apontar para o api-gateway e ganhou os graficos dos
relatorios e a validacao por campo. Os testes rodam contra uma API em
memoria, sem o back-end no ar (execucao de 02/12/2026):

```
 Test Files  7 passed (7)
      Tests  142 passed (142)
```

| Arquivo | Testes |
|---|---:|
| App.test.tsx (fluxos de tela) | 36 |
| adapters/pessoas.test.ts | 47 |
| adapters/plano-contas.test.ts | 16 |
| adapters/titulos.test.ts | 13 |
| adapters/despesas.test.ts | 11 |
| screens/graficos-do-relatorio.test.ts | 10 |
| ui/regras-dos-campos.test.ts | 9 |

## 2. Execucao integrada pelo api-gateway

Ambiente: MySQL 8.4 no Docker (porta 3307, um banco por servico), os sete
processos rodando (`naming-server`, `api-gateway` e os cinco servicos) e
todas as chamadas feitas em `http://localhost:9500/api`, como o front-end faz.

| # | Cenario | Dados | Esperado | Obtido |
|---|---|---|---|---|
| 1 | Plano de contas em arvore | GET /plano-contas | 200 | 200 |
| 2 | RN02 subconta sob conta analitica | superior 11.01 | 422 | 422 "A conta 'Caixa' nao e consolidada e por isso nao pode ter subcontas." |
| 3 | Cadastrar fornecedor e cliente | papeis FORNECEDOR / CLIENTE | 201 | 201 |
| 4 | Documento duplicado | mesmo documento | 422 | 422 |
| 5 | Lancar titulo a pagar com rateio | 1000 = 600 (21.03) + 400 (21.06) | 201 com categorias e pessoaNome copiados | 201; categorias "21.03 - Energia Eletrica" e "21.06 - Condominio"; pessoaNome "Fornecedor E2E" |
| 6 | RN05 simular dentro da validade do desconto | desconto 50 ate 10/12, simulado em 05/12 | 950,00 | 950,00 |
| 7 | RN01 rateio em categoria consolidada | categoria ATIVO | 422 | 422 |
| 8 | RN04 conta a pagar para cliente | pessoa so CLIENTE | 422 | 422 |
| 9 | Pagamento parcial e quitacao do restante | 400, depois saldo | PAGA, saldo 0 | PAGA, saldo 0 |
| 10 | RN07 quitar titulo ja quitado | novo pagamento | 422 | 422 |
| 11 | Consulta por periodo e situacao | PAGA, 01/12 a 31/12 | 200 | 200 |
| 12 | Lancar titulo a receber | cliente, rateio 11.03 | 201 | 201 |
| 13 | RN04 conta a receber para fornecedor | pessoa so FORNECEDOR | 422 | 422 |
| 14 | RN03 despesa prevista vira titulo | previsto 300, fatura 325 | 200 | 200 |
| 15 | Gerar titulo de novo da mesma despesa | mesma despesa | 422 | 422 "ja gerou o titulo" |
| 16 | Banco, agencia e conta corrente | cadastro em 3 niveis | 201 | 201 |
| 17 | Excluir banco com agencia | banco com 1 agencia | 422 | 422 |
| 18 | Cheque pre-datado de cliente | deposito futuro | 201 | 201 |
| 19 | RN15 cheque de quem nao e cliente | fornecedor | 422 | 422 |
| 20 | RN16 titulo vencido enviado a protesto | cartorio cadastrado | 201 | 201 |
| 21 | Lancamento de partida dobrada | credito 11.01, debito 21.03 | 201 | 201 |
| 22 | RN14 debito e credito na mesma conta | 11.01 / 11.01 | 422 | 422 |
| 23 | Resumo financeiro do periodo | 01/10 a 31/12 | 200, somando pagar e receber | 200; a pagar 2 titulos (1.325,00), a receber 1 titulo (800,00) |
| 24 | Totais por categoria | mesmo periodo | rateios dos dois servicos agrupados | 11.03 a receber 800; 21.03 a pagar 925 (600 + 325); 21.06 a pagar 400 |
| 25 | Inadimplencia | — | 200 | 200 |
| 26 | Recurso inexistente | /contas-pagar/999999 | 404 | 404 |
| 27 | Validacao | corpo vazio | 400 | 400 VALIDACAO |

Resultado: 34 chamadas (algumas linhas da tabela agrupam mais de uma),
todas com o status esperado.

### Colecao do Postman pelo api-gateway

[`docs/Projeto-CPR-microsservicos.postman_collection.json`](../Projeto-CPR-microsservicos.postman_collection.json)
executada em 02/12/2026, em ordem, com o banco recriado do zero
(`docker compose down -v && docker compose up -d`) e os 7 servicos no ar.
Intervalo de 600 ms entre as requisicoes, para nao esbarrar no RateLimiter.

```
1. Plano de Contas                        3 requisicoes   OK
2. Pessoas                                5 requisicoes   OK
3. Contas a Pagar                         7 requisicoes   OK
4. Contas a Receber                       3 requisicoes   OK
5. Despesas (RN03)                        3 requisicoes   OK
6. Relatorios                             3 requisicoes   OK
7. Bancos e Contas Correntes              5 requisicoes   OK
8. Cheques Pre-Datados                    8 requisicoes   OK
10. Cartorios e Protesto                  7 requisicoes   OK
11. Lancamentos Contabeis                 6 requisicoes   OK
9. Cenarios de Erro                       8 requisicoes   OK

Requisicoes: 58/58 sem falha  |  Verificacoes: 56/56 passaram
```

As mesmas 58 requisicoes e verificacoes que passaram no monolito (Etapa 1)
passam pelo gateway sem nenhuma alteracao na colecao alem do `baseUrl`.

## 3. Falhas parciais (servico fora do ar)

Cada servico foi derrubado com o restante do sistema no ar. Tempos medidos
pelo `curl` atraves do gateway.

### pessoa-service fora do ar, lancando contas a pagar

| Chamada | Status | Tempo | Mensagem | O que aconteceu |
|---|---|---|---|---|
| 1a | 503 | 1,58 s | "Nao foi possivel consultar o servico de pessoas. Tente novamente em alguns segundos." | Retry: 3 tentativas (0 s, +0,5 s, +1 s), depois o fallback |
| 2a | 503 | 0,017 s | "O servico de pessoas esta temporariamente indisponivel..." | Circuito ABERTO: a chamada nem saiu do conta-pagar-service |
| 3a e 4a | 503 | 0,017 s | idem | idem |

Estado do circuito em `/actuator/circuitbreakers` do conta-pagar-service:
`pessoa-service OPEN`, `plano-conta-service CLOSED`.

Log do conta-pagar-service (trecho):

```
WARN  c.i.c.integracao.PessoaIntegracao : Falha ao consultar o pessoa-service: feign.RetryableException: Connection refused
WARN  c.i.c.integracao.PessoaIntegracao : Circuito do pessoa-service ABERTO - chamada bloqueada
WARN  c.i.c.integracao.PessoaIntegracao : Circuito do pessoa-service ABERTO - chamada bloqueada
```

### plano-conta-service e conta-receber-service fora do ar

| Cenario | Status | Tempo | Observacao |
|---|---|---|---|
| Lancar conta a pagar COM rateio | 503 | 1,58 s | Precisa conferir a categoria (RN01) |
| Lancar conta a pagar SEM rateio | 201 | 0,045 s | Nao depende do plano-conta-service: continua funcionando |
| Relatorio resumo | 503 | 1,60 s | "...(conta-receber-service). O relatorio nao foi gerado para nao exibir dados incompletos." |
| Listar pessoas | 200 | — | pessoa-service e independente |
| Rota de contas a receber no gateway | 500 | — | Limitacao observada, ver abaixo |

**Limitacao observada:** logo depois que um servico cai, o Eureka ainda o
lista ate a renovacao do registro expirar (cerca de 90 s). Nesse intervalo o
gateway tenta a instancia morta e devolve 500. Passado o prazo, a rota
responde 503 "No servers available".

## 4. Identificador de correlacao

O lancamento de um titulo com rateio em duas categorias, feito pelo gateway,
recebeu o id `739efbef-a29a-48d5-808c-6cb2048b9c3b` (devolvido no cabecalho
`X-Correlation-Id`). Procurando esse id nos logs, aparece o caminho completo
da requisicao por quatro processos:

```
api-gateway          [739efbef-...] POST /api/contas-pagar
conta-pagar-service  [739efbef-...] Requisicao recebida: POST /api/contas-pagar
conta-pagar-service  [739efbef-...] Consultando a pessoa 1 no pessoa-service
pessoa-service       [739efbef-...] Requisicao recebida: GET /api/pessoas/1
conta-pagar-service  [739efbef-...] Consultando a categoria 10 no plano-conta-service
plano-conta-service  [739efbef-...] Requisicao recebida: GET /api/plano-contas/10
conta-pagar-service  [739efbef-...] Consultando a categoria 13 no plano-conta-service
plano-conta-service  [739efbef-...] Requisicao recebida: GET /api/plano-contas/13
```

## 5. Protecao contra sobrecarga

- **RateLimiter (insercoes):** numa sequencia de 35 lancamentos sem pausa
  (a primeira tentativa da medicao da secao 6), o monolito aceitou todos; o
  conta-pagar-service passou a responder `429 Too Many Requests` assim que a
  cota do ciclo (20 insercoes a cada 10 s) se esgotou.
- **Bulkhead (consultas):** configurado com 10 consultas simultaneas no
  conta-pagar-service e no conta-receber-service e 5 no relatorio-service;
  acima disso responde 503 SERVICO_OCUPADO.

## 6. Medicoes para a comparacao entre as arquiteturas

Mesma maquina, mesmo MySQL (Docker, porta 3307), monolito e microsservicos
no ar ao mesmo tempo. Cada operacao: 5 chamadas de aquecimento descartadas e
30 medidas. As insercoes foram espacadas em 0,6 s para nao esbarrar no
RateLimiter; a espera nao entra no tempo.

### Tempo de resposta (mediana / percentil 90)

| Operacao | Monolito (8080) | Microsservicos (gateway 9500) |
|---|---|---|
| GET /pessoas/{id} — 1 servico | 11,1 / 31,2 ms | 30,6 / 38,4 ms |
| GET /contas-pagar — listagem do periodo | 88,5 / 109,2 ms | 91,5 / 98,0 ms |
| POST /contas-pagar com rateio — valida pessoa e categoria | 36,2 / 59,4 ms | 60,6 / 74,0 ms |
| GET /relatorios/resumo — junta pagar e receber | 70,6 / 93,3 ms | 158,8 / 173,2 ms |

Leitura: toda requisicao passa a ter ao menos um salto a mais (o gateway).
Operacoes que consultam outros servicos somam uma chamada HTTP por servico
consultado: o lancamento faz 2 (pessoa e categoria) e o relatorio faz 2
(pagar e receber). A listagem, que usa so os dados copiados, ficou
praticamente igual.

### Tempo de inicializacao (log "Started ... in")

| Processo | Tempo |
|---|---|
| monolito | 9,7 s |
| naming-server | 9,4 s |
| api-gateway | 19,9 s |
| pessoa-service | 29,0 s |
| plano-conta-service | 28,4 s |
| conta-pagar-service | 30,1 s |
| conta-receber-service | 28,5 s |
| relatorio-service | 23,9 s |

Os servicos sobem em paralelo, mas o naming-server precisa estar no ar
antes. Na pratica o sistema distribuido fica disponivel em cerca de 45 s.

### Memoria (Working Set de cada processo Java, Windows)

| Processo | Memoria |
|---|---:|
| monolito | 349 MB |
| naming-server | 299 MB |
| api-gateway | 333 MB |
| pessoa-service | 567 MB |
| plano-conta-service | 427 MB |
| conta-pagar-service | 522 MB |
| conta-receber-service | 482 MB |
| relatorio-service | 287 MB |
| **Total dos microsservicos** | **2.917 MB** (cerca de 8,4 vezes o monolito) |

---

# Etapa 1 — Monolito

Execucao de 19/10/2026. O codigo do monolito esta em `backend/monolito/`.

## Back-end — `mvnw test`

Os testes rodam em H2 em memoria e nao dependem do MySQL estar no ar.

```
Running Alteracao de titulo
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 8.264 s -- in Alteracao de titulo
Running ContaPagarService � regras de negocio
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.160 s -- in ContaPagarService � regras de negocio
Running ContaPagar � regras da entidade
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.021 s -- in ContaPagar � regras da entidade
Running Integracao � fluxo completo de contas a pagar
Tests run: 19, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.660 s -- in Integracao � fluxo completo de contas a pagar
Running com.ifgoianomih.contas_pagar.ContasPagarApplicationTests
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.016 s -- in com.ifgoianomih.contas_pagar.ContasPagarApplicationTests
Running Dados comerciais do fornecedor
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.088 s -- in Dados comerciais do fornecedor
Running Consulta de pessoas
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.261 s -- in Consulta de pessoas
Running Calculadora de encargos (contexto do Strategy)
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.020 s -- in Calculadora de encargos (contexto do Strategy)
Running Desconto por pontualidade (RN05)
Running quando nao ha desconto a conceder
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.002 s -- in quando nao ha desconto a conceder
Running quando o titulo tem desconto com validade
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0 s -- in quando o titulo tem desconto com validade
Tests run: 0, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.013 s -- in Desconto por pontualidade (RN05)
Running Juros por atraso
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.139 s -- in Juros por atraso
Tests run: 85, Failures: 0, Errors: 0, Skipped: 0
```

## Front-end — `npm test`

```
 Test Files  5 passed (5)
      Tests  120 passed (120)
   Duration  18.14s
```

## Validacao da integracao

Com o banco recriado do zero (`docker compose down -v && docker compose up -d`),
as sete migrations foram aplicadas e o fluxo foi exercitado pelo navegador:

| Passo | Resultado |
|---|---|
| Tela de Clientes com banco vazio | "Nenhum registro cadastrado" |
| Cadastro pela interface | "Registro gravado" |
| Conferencia no MySQL | pessoa, endereco, cidade, telefone e pessoa_papel gravados |
| Navegacao pelas 13 telas | sem erro no console |

Consulta usada na conferencia:

```sql
SELECT p.id, p.nome, p.documento, e.logradouro, c.nome AS cidade, c.uf, t.numero
  FROM pessoa p
  LEFT JOIN endereco e ON e.pessoa_id = p.id
  LEFT JOIN cidade   c ON c.id = e.cidade_id
  LEFT JOIN telefone t ON t.pessoa_id = p.id;
```

```
id  nome                  documento           logradouro         cidade     uf  numero
1   Validacao Final Ltda  12.345.678/0001-99  Rua da Validacao   Morrinhos  GO  (64) 3413-0000
```

## Colecao do Postman

[`docs/Projeto-CPR.postman_collection.json`](../Projeto-CPR.postman_collection.json):
58 requisicoes em 11 pastas, em ordem de execucao, com verificacao automatica da
resposta e uma pasta dedicada aos cenarios que devem ser recusados.

Executada contra o banco recriado do zero:

```
1. Plano de Contas                        3 requisicoes   OK
2. Pessoas                                5 requisicoes   OK
3. Contas a Pagar                         7 requisicoes   OK
4. Contas a Receber                       3 requisicoes   OK
5. Despesas (RN03)                        3 requisicoes   OK
6. Relatorios                             3 requisicoes   OK
7. Bancos e Contas Correntes              5 requisicoes   OK
8. Cheques Pre-Datados                    8 requisicoes   OK
10. Cartorios e Protesto                  7 requisicoes   OK
11. Lancamentos Contabeis                 6 requisicoes   OK
9. Cenarios de Erro                       8 requisicoes   OK

58 requisicoes executadas, 0 com problema
```

As 15 recusas esperadas (422, 400 e 404) sao verificadas pelo proprio script de
cada requisicao: a requisicao so passa se o status for exatamente o previsto.
