# Documentação do Projeto — Monolito e Microsserviços

Projeto Integrador de Sistemas Distribuídos — IF Goiano, Campus Morrinhos.

Os itens seguem a numeração da seção 8 do enunciado. A primeira entrega (04/10/2026) foi a aplicação monolítica; a segunda (06/12/2026) é a mesma aplicação decomposta em microsserviços. Os itens 9, 10, 13, 18 e 19 são da segunda entrega; os demais foram atualizados para cobrir as duas arquiteturas.

| Versão | Código | Como executar |
|---|---|---|
| Monolito | [`backend/monolito/`](../monolito/) | Item 15 |
| Microsserviços | [`backend/microsservicos/`](../microsservicos/) | Item 15 e [`backend/microsservicos/README.md`](../microsservicos/README.md) |

Os números citados neste documento (testes, tempos, memória) vêm das evidências registradas em [`evidencias/testes.md`](evidencias/testes.md).

---

## 1. Descrição do Problema

O controle de contas a pagar e a receber é uma das atividades mais básicas e mais críticas de qualquer organização. Feito em planilha ou no papel, ele falha de formas previsíveis: títulos vencem sem ninguém perceber, descontos por pagamento antecipado são perdidos, não se sabe quanto a empresa realmente deve em um mês, e não há histórico confiável de quem pagou o quê e quando.

O sistema de referência deste projeto — descrito no livro *Delphi 4 — Contas a Pagar e a Receber* — resolvia esse problema em 1999, com uma aplicação desktop que rodava em um único computador, com banco de dados Paradox em arquivos locais. Esse modelo tem limitações claras hoje: não permite acesso simultâneo confiável, não se integra a outros sistemas, não roda em nuvem e depende de uma tecnologia descontinuada.

**O problema a resolver é a modernização desse sistema legado**: preservar as regras de negócio, que continuam válidas, e substituir a arquitetura por uma API REST capaz de servir a múltiplos clientes e de evoluir para uma arquitetura distribuída.

---

## 2. Objetivos da Aplicação

**Objetivo geral:** desenvolver uma aplicação em Spring Boot que informatize o controle de contas a pagar e a receber, preservando as regras de negócio do sistema original e expondo-as por uma API REST — primeiro como monolito e, depois, decomposta em microsserviços, para comparar as duas arquiteturas na prática.

**Objetivos específicos:**

1. Modelar o domínio financeiro em um banco relacional normalizado
2. Implementar as operações de cadastro, consulta, alteração e exclusão
3. Registrar a quitação de títulos, aplicando as regras de desconto e juros
4. Oferecer consultas por período, situação e categoria
5. Organizar o código em camadas e por domínio, preparando a decomposição da segunda etapa
6. Documentar as decisões técnicas e as diferenças em relação ao sistema original
7. Decompor o monolito em microsserviços com responsabilidade e banco de dados próprios
8. Implementar a comunicação entre os serviços e o tratamento de falhas parciais
9. Medir e comparar as duas arquiteturas

---

## 3. Regras de Negócio

As regras foram extraídas do capítulo 3 do livro (O Manual do Sistema). A coluna "origem" indica a página.

| ID | Regra | Origem |
|---|---|---|
| **RN01** | O plano de contas é hierárquico. Uma conta consolidada agrupa outras e **não recebe lançamento**; apenas contas analíticas aceitam rateio. | p. 48–49 |
| **RN02** | Toda conta tem um código único e pode ter uma conta superior. Uma conta não pode ser subordinada a si mesma nem a uma de suas descendentes. | p. 49 |
| **RN03** | Despesa não é título. Gastos fixos (água, luz, telefone, condomínio) são cadastrados antes como **previsão**, com valor previsto e previsão de pagamento. Quando a fatura chega, a previsão vira um título a pagar com o valor e o vencimento reais. | p. 51, 54–55 |
| **RN04** | Não se lança título para pessoa não cadastrada no papel correspondente: conta a pagar exige **fornecedor**, conta a receber exige **cliente**. | p. 56 |
| **RN05** | O desconto tem prazo de validade. Quitando até a data de validade, aplica-se o desconto; depois dela, não. Passado o vencimento, aplica-se acréscimo por dia de atraso. | p. 60 |
| **RN06** | Todo título tem um tipo: Duplicata, Nota Promissória ou Outros. | p. 60 |
| **RN07** | Quitação é registro, não exclusão. O título permanece na base com o histórico de pagamentos, para consulta e relatório. | p. 60 |
| **RN08** | O valor efetivo de uma quitação é `valor − desconto + acréscimo`, calculado na data do pagamento. | p. 60 |
| **RN09** | Um título pode ser quitado em mais de um pagamento. Enquanto houver saldo, a situação é PARCIAL. | extensão |
| **RN10** | O desconto é concedido uma única vez por título, mesmo em quitação parcelada. | extensão |
| **RN11** | Títulos com pagamento registrado não podem ser alterados nem cancelados. | extensão |
| **RN12** | A soma do rateio entre categorias deve ser igual ao valor do título. | extensão |
| **RN13** | Pessoas não são excluídas fisicamente, apenas inativadas, porque o histórico de títulos depende delas. | extensão |
| **RN14** | Todo lançamento contábil tem uma conta de crédito e uma de débito — partida dobrada. As duas precisam ser diferentes e nenhuma delas pode ser consolidada. Lançamento não se apaga: estorna-se. | p. 75 |
| **RN15** | O cheque pré-datado é um recebimento com data de depósito posterior à emissão, vinculado ao cliente e à conta corrente (banco e agência). Só quem tem o papel de cliente emite cheque; depois de movimentado, o cheque não é mais alterado nem excluído. | p. 61–62, 77 |
| **RN16** | O título enviado a cartório precisa estar vencido e ainda não recebido, e o cartório precisa estar cadastrado antes. A remessa guarda as datas de envio, protesto e baixa. | p. 62–63 |

As regras marcadas como "extensão" não existem no livro e foram acrescentadas pela equipe. Estão documentadas separadamente no item 17.

A numeração acima é a única em vigor. Ela é a mesma usada nos comentários do código e das migrations — RN14, RN15 e RN16 foram criadas justamente para não reaproveitar números já ocupados por RN02, RN08 e RN09.

Em RN15 e RN16 o livro define a estrutura dos dados (`ChequePre.db` e `Cartorio.db`, p. 77) e as telas, mas não o ciclo de vida. O ciclo do cheque (em carteira, depositado, compensado, devolvido) e a exigência de que o título esteja vencido para ir a protesto são extensões da equipe, pela mesma razão que levou a criar a situação da conta: o original derivava esses estados das datas preenchidas na tela.

---

## 4. Requisitos Funcionais

| ID | Requisito |
|---|---|
| RF01 | Cadastrar, consultar, alterar e inativar pessoas (clientes e fornecedores) |
| RF02 | Associar a uma pessoa múltiplos telefones e endereços |
| RF03 | Permitir que uma pessoa seja cliente e fornecedor simultaneamente |
| RF03a | Registrar os dados comerciais do fornecedor: condição de pagamento, desconto negociado, prazo de entrega e vendedor |
| RF04 | Manter o plano de contas hierárquico |
| RF05 | Listar apenas as categorias que aceitam lançamento |
| RF06 | Lançar título a pagar, com rateio entre categorias |
| RF07 | Lançar título a receber, com rateio entre categorias |
| RF08 | Simular o valor devido de um título em uma data, sem gravar |
| RF09 | Registrar pagamento de conta a pagar, total ou parcial |
| RF10 | Registrar recebimento de conta a receber, total ou parcial |
| RF11 | Cancelar título ainda não quitado |
| RF12 | Consultar títulos por período de vencimento e por situação |
| RF13 | Cadastrar despesas previstas |
| RF14 | Converter despesa prevista em título a pagar |
| RF15 | Emitir resumo financeiro do período |
| RF16 | Emitir totais por categoria do plano de contas |
| RF17 | Listar títulos vencidos e em aberto, com dias de atraso |
| RF18 | Marcar automaticamente como vencidos os títulos em aberto com vencimento passado |

---

## 5. Requisitos Não-Funcionais

| ID | Requisito | Como foi atendido |
|---|---|---|
| RNF01 | A API deve seguir o estilo REST | Recursos no plural, verbos HTTP, códigos de status adequados |
| RNF02 | A API deve ser documentada e navegável | Coleção do Postman com exemplos e descrições por requisição |
| RNF03 | Erros devem ter formato uniforme | `@RestControllerAdvice` com corpo padronizado |
| RNF04 | Dados de entrada devem ser validados antes do processamento | Bean Validation nos DTOs |
| RNF05 | O schema do banco deve ser versionado e reproduzível | Migrations Flyway |
| RNF06 | Valores monetários não podem sofrer erro de arredondamento | `BigDecimal` no código e `DECIMAL(14,2)` no banco |
| RNF07 | O ambiente deve ser reproduzível em qualquer máquina | Docker Compose para o banco, Maven Wrapper para o build |
| RNF08 | O código deve estar organizado para a decomposição futura | Pacotes por domínio, sem dependência entre `contapagar` e `contareceber` |
| RNF09 | A integridade dos dados deve ser garantida no banco | Chaves estrangeiras, UNIQUE e CHECK |
| RNF10 | Credenciais não devem estar no código em produção | Externalizadas em `application.properties`; valores locais versionados apenas para desenvolvimento |
| RNF11 | *(etapa 2)* Cada serviço deve ser executável e implantável de forma independente | Um projeto Maven, um processo e um banco por serviço |
| RNF12 | *(etapa 2)* A falha de um serviço não deve derrubar os demais | Retry, Circuit Breaker com fallback e timeouts nas chamadas entre serviços |
| RNF13 | *(etapa 2)* Os serviços devem se localizar sem endereço fixo no código | Registro e descoberta pelo Eureka (`naming-server`) |
| RNF14 | *(etapa 2)* O cliente deve conhecer um único endereço | `api-gateway` na porta 9500, com as mesmas rotas do monolito |
| RNF15 | *(etapa 2)* A API deve se proteger contra excesso de requisições | RateLimiter nas inserções e Bulkhead nas consultas pesadas |
| RNF16 | *(etapa 2)* Deve ser possível acompanhar uma requisição entre serviços | Identificador `X-Correlation-Id` gravado no log de cada serviço |

---

## 6. Principais Funcionalidades

**Cadastros.** Pessoas com múltiplos telefones e endereços, e papéis de cliente e fornecedor que podem coexistir. Plano de contas hierárquico, com distinção entre contas consolidadas e analíticas.

**Contas a pagar e a receber.** Lançamento com rateio entre categorias, simulação do valor devido, quitação total ou parcial com desconto e juros calculados, e cancelamento preservando o registro.

**Despesas.** Previsão de gastos fixos e conversão em título quando a fatura chega — o conceito mais característico do sistema original.

**Relatórios.** Resumo do período com previsto, quitado e em aberto; totais por categoria; e inadimplência com dias de atraso.

---

## 7. Modelo de Domínio

Ver [DIAGRAMAS.md](DIAGRAMAS.md), seções 1 e 2.

**Entidades centrais:**

- `Pessoa` — unifica Cliente e Fornecedor, que no livro eram duas tabelas quase idênticas
- `PlanoConta` — categoria financeira, auto-relacionada
- `ContaPagar` / `ContaReceber` — títulos, com estrutura espelhada
- `Pagamento` / `Recebimento` — registros de quitação
- `Despesa` — previsão que origina um título
- Tabelas de domínio: `Papel`, `SituacaoConta`, `TipoTitulo`, `FormaPagamento`, `Cidade`

**Relacionamentos que estruturam o modelo:**

| Tipo | Onde | Por quê |
|---|---|---|
| N:N | `pessoa` ↔ `papel` | Uma pessoa pode ser cliente e fornecedor |
| N:N com atributo | `conta_pagar` ↔ `plano_conta` | Rateio de um título entre categorias |
| 1:N | `pessoa` → `telefone`, `endereco` | Elimina o grupo repetitivo do livro |
| 1:N | `conta_pagar` → `pagamento` | Permite quitação parcial |
| 1:N auto | `plano_conta` → `plano_conta` | Hierarquia contábil |
| 1:1 opcional | `despesa` → `conta_pagar` | A previsão que virou título |

---

## 8. Arquitetura Monolítica

Ver [DIAGRAMAS.md](DIAGRAMAS.md), seções 3 e 4.

### Classificação do sistema

Pelos modelos de sistemas distribuídos vistos em aula, o sistema adota o **modelo cliente-servidor**: o servidor (aplicação Spring Boot) gerencia os dados e a lógica de negócio e aguarda requisições; os clientes (interface web, Postman ou qualquer consumidor HTTP) iniciam as requisições e cuidam da apresentação. A comunicação é **direta e síncrona**, sobre HTTP.

As características desse modelo valem tanto a favor quanto contra, e a equipe assume as duas:

| | Como se manifesta neste sistema |
|---|---|
| **Centralização dos recursos** | Uma base única garante consistência dos dados e simplifica backup, controle de acesso e atualização |
| **Ponto único de falha** | Se a aplicação ou o MySQL ficam fora do ar, todos os clientes param. Não há redundância |
| **Gargalo de desempenho** | Todas as requisições disputam o mesmo processo e a mesma conexão de banco |
| **Escalabilidade limitada** | Só é possível escalar verticalmente, ou replicar a aplicação inteira — não um módulo específico |

São justamente essas três limitações que motivam a segunda etapa. A decomposição em microsserviços não é um exercício gratuito: ela ataca o ponto único de falha e permite escalar só o módulo que precisa.

### Definição formal

A aplicação é **um único processo**, com **uma única base de dados** e **uma base de código centralizada**, atendendo à definição da seção 4 do enunciado.

**Organização em camadas:**

| Camada | Responsabilidade | Onde |
|---|---|---|
| Controladores | Receber HTTP, validar entrada, devolver status | `*Controller` |
| Serviços | Regras de negócio e controle transacional | `*Service` |
| Repositórios | Acesso a dados | `*Repository` |
| Entidades | Mapeamento objeto-relacional | `Pessoa`, `ContaPagar`, … |
| DTOs | Contrato da API, separado do banco | `*Dtos`, `dto/` |
| Tratamento de exceções | Tradução para códigos HTTP | `shared/exception` |
| Validações | Bean Validation nos DTOs | `@NotNull`, `@DecimalMin`, … |
| Configurações | CORS, datasource, Flyway | `shared/CorsConfig`, `application.properties` |

**Decisão estrutural:** os pacotes são organizados **por domínio** e não por camada. Cada pasta de primeiro nível (`pessoa`, `planoconta`, `contapagar`, `contareceber`, `despesa`, `relatorio`) contém suas próprias camadas. Isso tem uma consequência direta na segunda etapa: cada pacote já é um candidato a microsserviço, e a decomposição não exige reorganizar o código arquivo por arquivo.

---

## 9. Arquitetura de Microsserviços

Ver [DIAGRAMAS.md](DIAGRAMAS.md), parte 2.

A aplicação foi dividida em **cinco serviços de negócio** e **dois serviços de infraestrutura**, cada um em seu próprio projeto Maven, executado em seu próprio processo. É a mesma estrutura montada nas Aulas 10 a 12 com o `cambio-service`, o `book-service`, o `naming-server` e o `api-gateway`.

| Serviço | Porta | Responsabilidade | Banco | Depende de |
|---|---|---|---|---|
| `naming-server` | 9000 | Registro e descoberta dos serviços (Eureka) | — | — |
| `api-gateway` | 9500 | Ponto único de entrada: roteia `/api/**` para o serviço dono, CORS, identificador de correlação | — | Eureka |
| `pessoa-service` | 8000 | Clientes e fornecedores (pessoa, papel, endereço, telefone, cidade) | `pessoa_service` | — |
| `plano-conta-service` | 8100 | Plano de contas hierárquico e lançamentos contábeis | `plano_conta_service` | — |
| `conta-pagar-service` | 8200 | Títulos a pagar, pagamentos, rateio, despesas previstas | `conta_pagar_service` | pessoa, plano-conta |
| `conta-receber-service` | 8300 | Títulos a receber, recebimentos, cheques, bancos, cartórios e remessas | `conta_receber_service` | pessoa, plano-conta |
| `relatorio-service` | 8400 | Resumo financeiro, totais por categoria e inadimplência | sem banco | conta-pagar, conta-receber |

**Como uma requisição percorre o sistema.** O front-end e o Postman só conhecem o gateway (`http://localhost:9500/api`). O gateway consulta o Eureka, descobre onde está o serviço responsável pela rota e repassa a requisição, balanceando a carga se houver mais de uma instância (`lb://`). Se o serviço precisar de dados de outro — por exemplo, o `conta-pagar-service` precisa saber se a pessoa é fornecedora —, ele chama o outro serviço por REST, também localizado pelo Eureka.

**As rotas não mudaram.** Os caminhos `/api/...` e o formato JSON são os mesmos do monolito. O front-end passou a apontar para a porta 9500 e continuou funcionando sem nenhuma outra alteração; a mesma coleção do Postman serve para as duas versões, trocando apenas a variável `baseUrl`.

**Dados.** Um único MySQL 8.4 no Docker abriga um banco **separado** para cada serviço — o mesmo arranjo da Aula 10, em que `cambio_service` e `book_service` ficavam no mesmo servidor MySQL. Nenhum serviço lê ou grava o banco de outro: a URL de conexão de cada um aponta só para o seu banco, e cada um cria as próprias tabelas com o próprio Flyway. Por simplicidade, todos usam o mesmo usuário do MySQL (`cpr`); em produção, cada serviço teria um usuário com acesso apenas ao próprio banco. A justificativa e as consequências estão no item 12.

**Organização interna.** Cada serviço manteve a organização em camadas do monolito (controller, service, repository, entidade, DTO, exceções) e ganhou três pacotes novos, seguindo o molde da Aula 11:

| Pacote | O que contém | Exemplo |
|---|---|---|
| `proxy` | Interfaces `@FeignClient` que representam o outro serviço | `PessoaProxy`, `PlanoContaProxy` |
| `response` | Cópia do formato JSON devolvido pelo outro serviço (como a classe `Cambio` no `book-service`) | `PessoaResponse`, `PlanoContaResponse` |
| `integracao` | Chamada ao proxy protegida por Retry e Circuit Breaker, com fallback | `PessoaIntegracao`, `PlanoContaIntegracao` |

**Tecnologias.** Spring Boot 4.1, Spring Cloud 2025.1.5 (Netflix Eureka, OpenFeign, Gateway), Resilience4j 2.4 e Actuator — todas vistas nas Aulas 9 a 14. O Config Server (Aula 9) não foi usado nesta entrega: nenhuma regra de negócio depende de mudar configuração em tempo de execução, e ele seria mais um processo obrigatório no início da ordem de subida. Cada serviço tem o próprio `application.properties`.

---

## 10. Justificativa da Divisão dos Serviços

A divisão partiu de duas perguntas: **quais dados cada parte do sistema controla** e **quais regras de negócio precisam desses dados para decidir**. Como o monolito já estava organizado por domínio, foi possível medir isso diretamente pelas dependências entre pacotes:

| Pacote no monolito | Importava | Serviço de destino |
|---|---|---|
| `pessoa`, `dominio` (papel, cidade) | — | pessoa-service |
| `planoconta` | — | plano-conta-service |
| `lancamento` | `planoconta` | plano-conta-service |
| `contapagar` | `pessoa`, `planoconta`, `dominio` | conta-pagar-service |
| `despesa` | `contapagar`, `planoconta` | conta-pagar-service |
| `contareceber` | `pessoa`, `planoconta`, `dominio` | conta-receber-service |
| `cheque` | `banco`, `contareceber`, `pessoa` | conta-receber-service |
| `cartorio` | `contareceber` | conta-receber-service |
| `banco` | — | conta-receber-service |
| `relatorio` | `contapagar`, `contareceber` | relatorio-service |

**Pessoas e plano de contas são independentes.** Não dependem de nenhum outro pacote e são consultados por vários. Ficaram isolados porque são os dados de referência do sistema: mudam pouco, são lidos muito e qualquer outro serviço pode precisar deles.

**Contas a pagar e a receber ficaram separadas**, embora sejam estruturas espelhadas. No monolito os dois pacotes já não se conheciam, e as regras são diferentes (fornecedor de um lado, cliente do outro; pagamento de um lado, recebimento, cheque e protesto do outro). Separados, podem evoluir e escalar de forma independente — em uma organização com muito mais recebimentos do que pagamentos, só o `conta-receber-service` precisaria de mais instâncias.

**Despesa ficou com contas a pagar.** A despesa só existe para, um dia, virar um título a pagar (RN03). Separá-la criaria uma chamada de rede justamente na operação que precisa ser atômica — gerar o título e marcar a despesa como realizada. Juntas, a operação continua sendo uma única transação local.

**Lançamento contábil ficou com o plano de contas.** Ele só depende do plano de contas, e as duas contas da partida dobrada (RN14) precisam existir e ser analíticas. No mesmo banco, isso continua garantido por chave estrangeira. O menu do livro já agrupava os dois em "Plano de Contas: Manutenção · Lançamento".

**Banco, agência, conta corrente, cheque e cartório ficaram com contas a receber.** O cheque pré-datado é uma forma de recebimento (RN15) e é o único que usa a conta corrente; a remessa para cartório protesta títulos a receber (RN16). Colocá-los em outro serviço transformaria em chamadas de rede relacionamentos que hoje são chaves estrangeiras locais.

**Relatórios viraram um serviço sem banco.** No monolito o `RelatorioService` já não tinha repositório próprio: lia os de contas a pagar e a receber. Na nova arquitetura ele consulta os dois serviços pela API e monta o relatório na hora. A alternativa — manter uma base própria alimentada por eventos — foi considerada na primeira etapa, mas exigiria mensageria, que ficou fora do escopo da disciplina (item 13).

**Por que não mais serviços.** Separar, por exemplo, bancos e cheques em um serviço próprio criaria chamadas de rede para regras que hoje são garantidas pelo banco, sem ganho de escalabilidade real. A regra usada foi: só vira serviço separado o que tem dados próprios e pode funcionar sozinho.

---

## 11. Descrição das APIs

A documentação executável é a **coleção do Postman**: 58 requisições organizadas por domínio, com exemplos de corpo preenchidos e verificação automática da resposta. No Postman, *View Documentation* gera a página navegável da API.

| Versão | Coleção | Endereço (`baseUrl`) |
|---|---|---|
| Monolito | [`Projeto-CPR.postman_collection.json`](Projeto-CPR.postman_collection.json) | `http://localhost:8080/api` |
| Microsserviços | [`Projeto-CPR-microsservicos.postman_collection.json`](Projeto-CPR-microsservicos.postman_collection.json) | `http://localhost:9500/api` (gateway) |

As duas coleções têm as mesmas requisições: nos microsserviços, as rotas e o JSON foram mantidos, e só o endereço muda. O contrato detalhado está em [CONTRATO-API.md](CONTRATO-API.md); cada serviço tem também um README próprio com as suas rotas, em `backend/microsservicos/<serviço>/README.md`.

**Convenções adotadas:**

| Situação | Status | Corpo |
|---|---|---|
| Consulta bem-sucedida | 200 | Recurso ou lista |
| Criação bem-sucedida | 201 | Recurso criado, com header `Location` |
| Exclusão bem-sucedida | 204 | Vazio |
| Dados de entrada inválidos | 400 | Lista dos campos com erro |
| Recurso inexistente | 404 | Mensagem |
| Violação de restrição do banco | 409 | Mensagem |
| Violação de regra de negócio | 422 | Mensagem explicando a regra |
| *(microsserviços)* Excesso de inserções no ciclo (RateLimiter) | 429 | `LIMITE_REQUISICOES` |
| *(microsserviços)* Outro serviço fora do ar (fallback) | 503 | `SERVICO_INDISPONIVEL`, dizendo qual serviço |
| *(microsserviços)* Consultas simultâneas demais (Bulkhead) | 503 | `SERVICO_OCUPADO` |

**Formato de erro:**

```json
{
  "timestamp": "2026-09-30T20:23:05.536-03:00",
  "status": 422,
  "erro": "REGRA_NEGOCIO",
  "mensagem": "A categoria 'PASSIVO CIRCULANTE' e consolidada e nao aceita lancamento.",
  "campos": []
}
```

Em erros de validação, `campos` traz o nome de cada campo e a mensagem correspondente.

**Decisão de desenho:** a quitação é `POST` em um sub-recurso (`/contas-pagar/{id}/pagamento`) e não `PUT` no título. Quitar não é editar um campo: é uma ação de negócio com regra própria, que calcula encargos e muda a situação. Esse desenho também ajudou na segunda etapa: por ser uma ação separada, foi possível tratá-la como operação não repetível (o Retry nunca reenvia um `POST`; ver item 13).

---

## 12. Estratégia de Persistência

**Banco de dados.** MySQL 8.4 em contêiner Docker (porta 3307 no computador, para não conflitar com um MySQL instalado localmente). No monolito, um único banco (`cpr`) compartilhado por toda a aplicação, como é próprio dessa arquitetura. Nos microsserviços, um banco por serviço — ver "Persistência nos microsserviços" abaixo.

**Versionamento do schema.** Flyway, com migrations numeradas em `src/main/resources/db/migration`. Nenhuma alteração de schema é feita manualmente: toda mudança é um arquivo novo, aplicado automaticamente na inicialização. O Hibernate roda com `ddl-auto=validate`, ou seja, ele **valida** que as entidades batem com o schema, mas nunca o altera.

**Normalização.** O modelo foi normalizado até a 3ª Forma Normal. As violações do modelo original e suas correções estão na tabela do [DIAGRAMAS.md](DIAGRAMAS.md), seção 2.

**Integridade.** Garantida no banco, e não apenas na aplicação: chaves estrangeiras em todos os relacionamentos, `UNIQUE` em documento de pessoa, código de conta e número de título, e `CHECK` em valores monetários e coerência de datas.

**Valores monetários.** `BigDecimal` em Java e `DECIMAL(14,2)` no banco. `double` foi descartado por introduzir erro de arredondamento inaceitável em valores financeiros.

**Carregamento.** `open-in-view` desabilitado, o que força a conversão de entidade em DTO a acontecer dentro da transação, no service. É mais trabalhoso, mas evita consultas inesperadas ao banco durante a serialização da resposta.

### Persistência nos microsserviços

O enunciado pede que cada serviço mantenha autonomia sobre seus dados e que a equipe justifique a estratégia "especialmente nos casos em que uma operação depender de informações mantidas por outro microsserviço". As decisões foram estas:

**Um banco por serviço, no mesmo servidor MySQL.** O script [`backend/docker/mysql-init/01-bancos-dos-microsservicos.sql`](../docker/mysql-init/01-bancos-dos-microsservicos.sql) cria `pessoa_service`, `plano_conta_service`, `conta_pagar_service` e `conta_receber_service` na primeira subida do contêiner. As tabelas de cada banco são criadas pelo Flyway do próprio serviço. Compartilhar o servidor é uma simplificação para o ambiente de desenvolvimento, a mesma da Aula 10; o que importa para a autonomia é que nenhum serviço acessa o banco de outro.

**Sem chave estrangeira entre serviços.** As colunas `pessoa_id`, `plano_conta_id` e `lancamento_id` continuam existindo com o mesmo nome, mas sem FK: a tabela referenciada está no banco de outro serviço. Uma FK entre bancos até seria possível no mesmo servidor MySQL, mas amarraria os serviços ao mesmo servidor e faria um serviço bloquear operações do outro — exatamente o acoplamento que a divisão quer eliminar. A integridade passou a ser conferida pela aplicação: **antes de gravar**, o serviço consulta o dono do dado por REST. O `conta-pagar-service` pergunta ao `pessoa-service` se a pessoa existe e é fornecedora (RN04) e ao `plano-conta-service` se a categoria é analítica (RN01). Se o dono não responde, a operação é recusada (503), e não gravada com um vínculo não conferido.

**Cópia dos dados exibidos.** No lançamento, o título guarda uma cópia do nome e do documento da pessoa (`pessoa_nome`, `pessoa_documento` — o documento é o CPF/CNPJ, o "CGC" do livro) e o rótulo da categoria (`categoria`, como "21.03 - Energia Eletrica"). Sem isso, cada listagem precisaria chamar o `pessoa-service` uma vez por título. O preço é a **consistência eventual** vista na Aula 7: se o nome da pessoa mudar no `pessoa-service`, os títulos antigos continuam com o nome antigo até serem alterados. Para um título financeiro isso é aceitável — o nome registrado é o da época da operação.

**Tabelas de domínio duplicadas.** `situacao_conta`, `tipo_titulo` e `forma_pagamento` existem nos bancos de contas a pagar e de contas a receber, com os mesmos códigos. São dados fixos, usados só por esses dois serviços; consultá-los por rede a cada título seria custo sem benefício.

**Dentro de cada serviço, nada mudou.** Relações que ficaram no mesmo serviço mantiveram as chaves estrangeiras: título e pagamento, título e rateio, despesa e título, banco/agência/conta corrente/cheque, cartório e remessa, lançamento e plano de contas. As transações continuam locais e atômicas (`@Transactional`).

**O que se perdeu.** No monolito, a FK do rateio impedia excluir uma categoria em uso. Agora os rateios estão em outros bancos, e o `plano-conta-service` não sabe se a categoria é usada. Criar uma consulta de volta (plano-conta perguntando a pagar e a receber) geraria dependência circular entre serviços. A decisão foi aceitar a limitação: os títulos guardam a cópia do rótulo da categoria, então continuam legíveis mesmo se ela for excluída.

**DER de cada banco:** [DIAGRAMAS.md](DIAGRAMAS.md), parte 2.

---

## 13. Forma de Comunicação entre os Serviços

Ver [DIAGRAMAS.md](DIAGRAMAS.md), parte 2 (comunicação e sequência).

### Mecanismo escolhido

Toda a comunicação é **síncrona, por REST sobre HTTP**, com os mecanismos das Aulas 10 a 14:

| Quem chama | Quem responde | Para quê | Como |
|---|---|---|---|
| Front-end / Postman | `api-gateway` | Qualquer operação | HTTP; único endereço conhecido pelo cliente |
| `api-gateway` | Serviço dono da rota | Repassar a requisição | Spring Cloud Gateway, rotas `RouteLocator` com `lb://` (Aula 12) |
| `conta-pagar-service` | `pessoa-service` | RN04: a pessoa existe e é fornecedora? | OpenFeign `PessoaProxy` (Aula 11) |
| `conta-pagar-service` | `plano-conta-service` | RN01: a categoria é analítica? | OpenFeign `PlanoContaProxy` |
| `conta-receber-service` | `pessoa-service` | RN04 e RN15: a pessoa existe e é cliente? | OpenFeign `PessoaProxy` |
| `conta-receber-service` | `plano-conta-service` | RN01 no rateio | OpenFeign `PlanoContaProxy` |
| `relatorio-service` | `conta-pagar-service`, `conta-receber-service` | Títulos do período para montar o relatório | OpenFeign `ContaPagarProxy`, `ContaReceberProxy` |
| Todos | `naming-server` | Registrar-se e descobrir os outros | Eureka (Aula 11) |

**Por que síncrona.** Nas chamadas de validação, o serviço **precisa da resposta antes de gravar**: não faz sentido aceitar um título e só depois descobrir que a pessoa não é fornecedora. No relatório, a resposta é montada na hora da consulta.

**Por que não mensageria.** Na primeira etapa a equipe previu alimentar os relatórios por eventos assíncronos. Filas e eventos (RabbitMQ, Kafka) aparecem nas aulas apenas como conceito (Aula 7), e a disciplina trabalhou a comunicação síncrona com Feign, Eureka, Gateway e Resilience4j. A equipe preferiu aprofundar o que foi ensinado a acrescentar uma ferramenta que não seria dominada. A consequência foi assumida: o `relatorio-service` depende de pagar e receber estarem no ar (ver a pergunta 1).

### As perguntas da seção 6 do enunciado

**1. O que acontece quando um serviço está indisponível?**
O serviço que depende dele responde **503 com uma mensagem clara**, em vez de ficar esperando ou devolver erro 500. Quem faz isso é o *fallback* das classes `integracao/*Integracao` (Aula 12). O efeito fica restrito ao que de fato depende do serviço caído. Com o `plano-conta-service` fora do ar, por exemplo, lançar um título **com** rateio responde 503, mas lançar um título **sem** rateio continua funcionando (201 em 45 ms), e o cadastro de pessoas segue normal. No `relatorio-service` a decisão foi responder 503 em vez de um relatório com metade dos dados: um saldo calculado só com as contas a pagar seria um número falso. Evidência: [evidencias/testes.md](evidencias/testes.md), seção 3.

**2. Como um serviço identifica outro?**
Pelo **nome**, através do **Eureka** (`naming-server`, Aula 11). Ao subir, cada serviço se registra com o seu `spring.application.name`. As interfaces Feign usam `@FeignClient(name = "pessoa-service")`, sem URL fixa, e o gateway usa `lb://pessoa-service`. Assim nenhum serviço guarda a porta ou o IP de outro, e uma segunda instância de um serviço entra no balanceamento sem mudar nenhuma configuração. O intervalo de atualização da lista foi reduzido de 30 s para 5 s nos serviços que chamam outros, para eles enxergarem logo os serviços recém-iniciados.

**3. Como tratar falhas de comunicação?**
Em três camadas:

| Mecanismo | Configuração | Para quê |
|---|---|---|
| **Timeout** do Feign | conexão 2 s, leitura 3 s (5 s no relatório) | Uma chamada a um serviço travado não pode prender a thread indefinidamente |
| **Retry** (Aula 12) | 3 tentativas; espera de 500 ms, dobrando a cada tentativa (backoff exponencial) | Superar falhas passageiras de rede |
| **Fallback** | Esgotadas as tentativas, `ServicoIndisponivelException` → 503 | Responder de forma clara e controlada |

O Retry **não repete** respostas 404 (pessoa inexistente não é falha de comunicação, é resposta válida) nem chamadas bloqueadas pelo circuito aberto (repetir só atrasaria a resposta). Esses casos estão em `ignore-exceptions` no `application.properties` e cobertos pelo `ResilienciaPessoaIntegracaoTest`.

**4. Como evitar que uma falha se propague para toda a aplicação?**
Com o **Circuit Breaker** (Aula 12). Ele observa as últimas 10 chamadas; com pelo menos 5 registradas e 50% ou mais de falhas, **abre** por 15 s. Aberto, ele recusa as chamadas na hora, sem nem tentar o serviço doente. Assim o serviço que chama não acumula threads esperando timeout, e o serviço doente não é sobrecarregado enquanto se recupera. Passados os 15 s, entra em HALF_OPEN e deixa passar 3 chamadas de teste para decidir se fecha. Na medição, com o `pessoa-service` derrubado, a primeira chamada levou 1,58 s (três tentativas) e, com o circuito aberto, as seguintes levaram 17 ms.

Dois mecanismos da Aula 14 completam a proteção, agora contra excesso de carga e não contra falha:

- **RateLimiter** nas inserções (lançar título, registrar pagamento ou recebimento, cadastrar pessoa, despesa, cheque, remessa, plano de contas e lançamento contábil): no máximo 20 por ciclo de 10 s em cada instância. Acima disso a resposta é 429. Isso impede que uma rajada de inserções, inclusive de dados falsos, sobrecarregue o serviço.
- **Bulkhead** nas consultas pesadas (listagem de contas a pagar e a receber por período, relatórios): no máximo 10 consultas executando ao mesmo tempo (5 no relatório). A excedente recebe 503 na hora, em vez de todas disputarem o banco e deixarem o serviço lento para todo mundo.

**5. Como garantir que uma operação não seja executada de forma duplicada?**
Sem biblioteca adicional, combinando regras que já existiam com um cuidado na configuração do Retry:

| Situação | Proteção |
|---|---|
| Mesmo título enviado duas vezes | Número do título único: conferido pelo service (422) e garantido pelo `UNIQUE` do banco |
| Quitar duas vezes | RN07: título quitado não aceita novo pagamento (422) |
| Gerar título duas vezes da mesma despesa | RN03: a despesa guarda o título gerado e recusa a segunda geração; `UNIQUE (conta_pagar_id)` no banco |
| Reenvio automático pela própria aplicação | O **Retry só é aplicado em consultas `GET`**, que são idempotentes (Aula 8): repetir um `GET` não cria nada. Nenhum `POST` é repetido automaticamente |

Os três primeiros casos estão no `OperacoesDuplicadasTest`. A primeira etapa previa uma chave de idempotência no cabeçalho da quitação; ela foi substituída por essas regras, que cobrem os casos do domínio sem um mecanismo novo. Limitação conhecida: dois `POST` idênticos que chegam **ao mesmo tempo** passam juntos pela conferência do service, e o `UNIQUE` do banco barra o segundo com 409 em vez de 422. Nada é duplicado, mas a mensagem é a genérica de conflito.

**6. Como acompanhar uma requisição que percorre vários serviços?**
Com um **identificador de correlação**. O `api-gateway` gera um id para cada requisição e o envia no cabeçalho `X-Correlation-Id` (classe `filter/CorrelationIdFilter`). Cada serviço lê o id e o coloca no log (o MDC do slf4j), de modo que toda linha de log daquela requisição sai com o id entre colchetes. O Feign repassa o mesmo cabeçalho nas chamadas a outros serviços (`CorrelationIdFeignInterceptor`). O id também volta na resposta, para quem testa pelo Postman. Procurando esse id nos logs, reconstrói-se o caminho completo. A evidência mostra um lançamento passando pelo gateway, pelo `conta-pagar-service`, pelo `pessoa-service` e pelo `plano-conta-service`. Completam o monitoramento o painel do Eureka (quem está no ar) e o Actuator de cada serviço (`/actuator/health`, `/actuator/circuitbreakers`, `/actuator/ratelimiters`, `/actuator/bulkheads`).

**7. Como manter a consistência dos dados em uma arquitetura distribuída?**
Combinando consistência forte onde ela é necessária e consistência eventual onde ela é aceitável (Aula 7):

- **Forte, dentro de cada serviço.** Toda escrita é uma transação local ACID. Título, rateio e pagamento são gravados juntos ou nenhum é gravado.
- **Validação antes de gravar.** Um título só é gravado depois que os serviços donos confirmam a pessoa e a categoria. Se a confirmação não vem, o título não é gravado. Não existe "gravar agora e conferir depois".
- **Eventual nas cópias.** O nome da pessoa e o rótulo da categoria copiados no título podem ficar desatualizados se forem alterados na origem. É uma escolha consciente (item 12).
- **Sem transação distribuída.** Nenhuma operação precisa gravar em dois serviços ao mesmo tempo. A divisão foi feita para isso (item 10): por exemplo, despesa e título ficaram no mesmo serviço justamente porque "gerar o título e marcar a despesa como realizada" precisa ser atômico.

---

## 14. Tratamento de Falhas

**Validação de entrada.** Bean Validation nos DTOs rejeita a requisição antes que ela chegue ao service, devolvendo 400 com a lista de campos inválidos.

**Violação de regra de negócio.** Lançada como `NegocioException` e traduzida para 422, com mensagem que explica a regra violada em linguagem compreensível pelo operador.

**Recurso inexistente.** `RecursoNaoEncontradoException` → 404.

**Integridade do banco.** `DataIntegrityViolationException` → 409. É a rede de segurança para casos em que a validação da aplicação não alcança, como uma exclusão que violaria uma chave estrangeira.

**Atomicidade.** Todo método de escrita é `@Transactional`. Se uma exceção ocorre no meio da operação, a transação é revertida inteira — não existe título gravado sem o rateio, nem pagamento sem a atualização da situação.

**Tratamento central.** Um único `@RestControllerAdvice` concentra todas as traduções. Nenhum controller tem `try/catch`.

### Falhas na versão em microsserviços

Tudo o que está acima continua valendo dentro de cada serviço — cada um tem o próprio `ApiExceptionHandler`, com o mesmo formato de erro. A distribuição acrescentou falhas que não existiam no monolito, tratadas como descrito no item 13:

| Falha | Tratamento | Resposta |
|---|---|---|
| Serviço consultado fora do ar ou lento | Timeout do Feign + Retry (3 tentativas, backoff exponencial) + fallback | 503 `SERVICO_INDISPONIVEL`, dizendo qual serviço |
| Falhas seguidas no mesmo serviço | Circuit Breaker abre por 15 s; as chamadas falham na hora | 503, em milissegundos |
| Pessoa ou categoria inexistente no outro serviço | 404 do outro serviço vira `RecursoNaoEncontradoException`, sem repetir e sem contar como falha | 404 |
| Excesso de inserções | RateLimiter, 20 a cada 10 s por instância | 429 `LIMITE_REQUISICOES` |
| Consultas simultâneas demais | Bulkhead, 10 por serviço (5 no relatório) | 503 `SERVICO_OCUPADO` |
| Um dos serviços do relatório fora do ar | Fallback recusa o relatório inteiro, para não exibir saldo incompleto | 503 |

**Nada é gravado pela metade.** As validações em outros serviços acontecem antes da gravação; se uma delas falha, a transação local nem chega a gravar. Isso está verificado em `IndisponibilidadeServicoTest`, que confere que nenhum título foi gravado depois do 503.

**Limitações conhecidas:**

- Logo depois que um serviço cai, o Eureka ainda o lista por até cerca de 90 s, e nesse intervalo o gateway responde 500 nas rotas dele. Passado o prazo, a resposta vira 503.
- Uma resposta 4xx do serviço remoto que não seja 404 (por exemplo, 400) é tratada como falha de comunicação: é repetida e vira 503. Nas chamadas atuais, que são consultas por id, isso não acontece na prática.
- O RateLimiter conta as requisições por instância do serviço, e não por cliente: um cliente que esgote a cota bloqueia os demais até o ciclo renovar.

---

## 15. Procedimentos para Executar

Pré-requisitos: Java 21 e Docker. O banco é o mesmo para as duas versões: na pasta `backend/`, `docker compose up -d` sobe o MySQL na porta 3307 e, na primeira vez, cria o banco do monolito (`cpr`) e os quatro bancos dos microsserviços.

**Monolito:** na pasta `backend/monolito/`, `mvnw.cmd spring-boot:run`. Sobe na porta 8080; o Flyway cria o schema e carrega os dados de domínio.

**Microsserviços:** na pasta `backend/microsservicos/`, o script `subir-microsservicos.ps1` abre um terminal para cada serviço, na ordem certa. Manualmente, a ordem é:

1. `naming-server` (porta 9000) — os outros precisam dele para se registrar;
2. os cinco serviços de negócio, em qualquer ordem (portas 8000 a 8400);
3. `api-gateway` (porta 9500).

Cada um sobe com `mvnw.cmd spring-boot:run` na própria pasta. Antes de usar, confira no painel do Eureka (`http://localhost:9000`) se todos aparecem; logo depois de subir, as primeiras chamadas podem responder 503 por alguns segundos, até o gateway enxergar os serviços. A API fica em `http://localhost:9500/api`.

**Front-end:** na pasta `frontend/`, `npm install` e `npm run dev`. Por padrão ele usa o gateway; para usar o monolito, suba com `VITE_API_URL=http://localhost:8080/api`.

Passo a passo completo, endereços do Actuator e como recriar os bancos: [`backend/microsservicos/README.md`](../microsservicos/README.md) e [README.md](../../README.md) da raiz.

---

## 16. Testes Realizados

### Testes automatizados em JUnit

**85 testes**, executados pelo build com `mvnw test`. Rodam em **H2 em memória**, sem depender do MySQL estar no ar.

| Classe | Testes | O que verifica |
|---|---|---|
| `DescontoPorPontualidadeTest` | 8 | RN05 isolada: antes, no limite e depois da validade; desconto ausente, zerado, negativo e já consumido |
| `JurosPorAtrasoTest` | 8 | Juros proporcionais (teste parametrizado com 4 faixas de atraso); antes, no dia e depois do vencimento |
| `CalculadoraEncargosTest` | 5 | O contexto do Strategy somando as políticas, inclusive com uma política nova acrescentada em tempo de teste |
| `ContaPagarTest` | 7 | Saldo, desconto disponível, condição de quitado, e a RN10 em quitação parcelada |
| `ContaPagarServiceTest` | 20 | Regras de lançamento e quitação com repositórios simulados (Mockito): RN01, RN04, RN07, RN09, RN11, RN12 |
| `ContaPagarIntegracaoTest` | 19 | Fluxo completo pela API, do controller ao banco |
| `AlteracaoTituloTest` | 7 | Alteração do título: reconciliação do rateio, troca de fornecedor, número e tipo, e a RN04 na alteração |
| `PessoaConsultaTest` | 5 | Consulta de pessoas combinando nome e papel, e a ordem de telefones e endereços |
| `DadosComerciaisFornecedorTest` | 5 | Condição de pagamento, desconto negociado, prazo de entrega e vendedor |
| `ContasPagarApplicationTests` | 1 | Carga do contexto |

**O teste de integração** sobe o contexto inteiro e exercita o fluxo em ordem: cadastrar fornecedor e cliente, consultar o plano de contas, tentar as operações que devem falhar, lançar o título com rateio, simular nas três faixas de data, pagar parcialmente, quitar o restante e conferir que o desconto não se repetiu. Passa por controller, service, repositório, JPA e banco.

**Tipos de teste cobertos**, conforme a seção 9 do enunciado:

| Exigência | Onde |
|---|---|
| Testes das regras de negócio | `ContaPagarServiceTest`, testes das políticas |
| Testes dos controladores e endpoints | `ContaPagarIntegracaoTest` (MockMvc, status 200/201/400/404/422) |
| Testes de integração com o banco | `ContaPagarIntegracaoTest` (H2 real, JPA) |
| Testes de situações de erro | 12 cenários de recusa entre service e integração |
| Testes de entradas inválidas | Campos obrigatórios, valor negativo, datas incoerentes |
| Testes de operações repetidas | RN07 (quitação dupla), documento e título duplicados |

A saída das execuções está em [`docs/evidencias/testes.md`](evidencias/testes.md).

### Pendência do monolito

> No monolito, contas a receber e despesas não têm testes próprios: como contas a receber é espelho de contas a pagar e compartilha as mesmas políticas de encargo, o risco é baixo, mas a cobertura é assimétrica. Na versão em microsserviços essa lacuna foi fechada (o `conta-receber-service` tem a própria suíte).

### Testes da versão em microsserviços

**145 testes JUnit**, todos passando, distribuídos nas suítes de cada serviço. Cada suíte roda sozinha, sem os outros serviços no ar: o banco é um H2 em memória, o Eureka fica desligado e as chamadas a outros serviços são simuladas com `@MockitoBean`.

| Serviço | Testes |
|---|---:|
| pessoa-service | 20 |
| plano-conta-service | 10 |
| conta-pagar-service | 91 |
| conta-receber-service | 16 |
| relatorio-service | 8 |

Os testes do monolito foram portados para os serviços correspondentes, com os mesmos cenários. Foram acrescentados os tipos que só fazem sentido na arquitetura distribuída e que a seção 9 do enunciado pede:

| Exigência | Onde |
|---|---|
| Comunicação entre microsserviços | `ComunicacaoMicrosservicosTest` — cada serviço é consultado uma vez; nome e categoria ficam copiados; a listagem não chama ninguém |
| Indisponibilidade de um serviço | `IndisponibilidadeServicoTest` — 503 e nada gravado; `IntegracaoFallbackTest` no relatório |
| Retry e Circuit Breaker reais | `ResilienciaPessoaIntegracaoTest` — com o Resilience4j de verdade e só a interface Feign simulada: 3 tentativas, 404 sem repetir, circuito abrindo e recusando sem chamar o outro serviço |
| Operações repetidas ou duplicadas | `OperacoesDuplicadasTest` — mesmo título duas vezes, quitar duas vezes, gerar título duas vezes da mesma despesa |

Além dos testes automatizados, o sistema completo foi executado de ponta a ponta pelo gateway (34 chamadas cobrindo todas as áreas da coleção do Postman), os serviços foram derrubados um a um para observar as falhas parciais, e as duas arquiteturas foram medidas lado a lado. Todos os resultados, com cenário, dados, resultado esperado e resultado obtido, estão em [`evidencias/testes.md`](evidencias/testes.md).

## 17. Dificuldades Encontradas

**O modelo do livro é desnormalizado.** Telefone, ramal e fax eram colunas lado a lado; cidade e estado ficavam na linha do cliente; cliente e fornecedor eram duas tabelas quase idênticas. Decidir o que normalizar e o que preservar exigiu separar o que é regra de negócio do que é limitação da tecnologia de 1999.

**O livro não tem situação da conta.** Ela era derivada na tela, a partir dos campos de data. Como o enunciado exige situação como dado, foi preciso criá-la e decidir as transições — incluindo o estado PARCIAL, que não existe no original.

**Desconto com quitação parcial gerou um bug real.** A primeira implementação concedia o desconto integral a cada pagamento, e o título ficava com situação PAGA e saldo diferente de zero ao mesmo tempo. A correção foi rastrear o desconto já concedido e calcular o saldo considerando os encargos aplicados. O bug só apareceu porque o fluxo foi testado de ponta a ponta, e não assumido como correto.

**Spring Boot 4 modularizou as autoconfigurações.** A dependência `flyway-core` sozinha não ativa as migrations: é necessário também `org.springframework.boot:spring-boot-flyway`. O sintoma era enganoso — a aplicação subia, mas o Hibernate acusava tabela inexistente.

**Compilação incremental mascarou erros.** `mvnw compile` reportou sucesso enquanto a aplicação falhava ao subir com `Unresolved compilation problem`. Apenas `clean compile` revelou os erros reais. Passou a ser prática do grupo sempre usar `clean`.

**LazyInitializationException ao serializar a resposta.** Com `open-in-view` desabilitado, converter a entidade em DTO no controller falhava, porque as coleções já não estavam disponíveis fora da transação. A solução foi mover a conversão para dentro do service — que é também a decisão arquiteturalmente correta.

### Dificuldades da segunda etapa

**Spring Boot 4 e as bibliotecas da nuvem.** Foi preciso confirmar qual versão do Spring Cloud é compatível com o Spring Boot 4.1 (a 2025.1.5) e seguir a receita da Aula 14 para o Resilience4j: acrescentar `resilience4j-spring-boot4` e excluir o `resilience4j-spring-boot3` que vem junto do starter. Essa exclusão deixa um aviso `TypeNotPresentException` no log de inicialização, que não impede o serviço de subir.

**O gateway respondia 503 logo depois de subir.** O sintoma era "No servers available" para serviços que estavam no ar. A causa é que cada cliente do Eureka atualiza a lista de instâncias a cada 30 s. A solução foi reduzir esse intervalo para 5 s nos serviços que chamam outros, e registrar a espera no procedimento de execução.

**Fallback não pode esconder um "não encontrado".** A primeira ideia era tratar qualquer erro da chamada Feign como serviço indisponível. Mas uma pessoa inexistente é uma resposta válida do `pessoa-service`, não uma falha: se fosse tratada como falha, seria repetida três vezes, contaria para abrir o circuito e chegaria ao usuário como 503. Foi preciso traduzir o 404 para `RecursoNaoEncontradoException` antes do Retry e configurar o Retry e o Circuit Breaker para ignorá-la.

**Campos com nomes diferentes entre os serviços espelhados.** O total quitado se chama `totalPago` em contas a pagar e `totalRecebido` em contas a receber. O `relatorio-service` lê os dois com a mesma classe, e sem tratar os dois nomes os recebimentos apareceriam zerados no relatório. Os testes com dados simulados não teriam mostrado o problema: ele foi encontrado comparando os contratos dos dois serviços.

**CORS duplicado.** Com o CORS configurado no gateway e em cada serviço, o navegador receberia o cabeçalho `Access-Control-Allow-Origin` duas vezes e recusaria a resposta. O CORS ficou só no gateway.

**Conflito de porta com um MySQL local.** O MySQL do Docker não subia porque um MySQL instalado no Windows já ocupava a porta 3306. O contêiner passou a usar a 3307 no computador.

**Defeitos do monolito encontrados ao escrever os testes da etapa 2.** Três defeitos foram corrigidos na versão em microsserviços. O monolito foi mantido como entregue na primeira etapa, para a comparação:

- alterar um título com vencimento anterior à emissão só era barrado pelo `CHECK` do banco, e o usuário recebia o erro genérico de conflito (409) em vez da mensagem da regra; agora a regra é conferida no service (422);
- uma pessoa inativada (RN13) ainda podia receber títulos e cheques novos; agora é recusada (422);
- os totais do relatório somavam títulos cancelados; agora títulos com situação CANCELADA ficam fora do resumo e dos totais por categoria.

---

## 18. Comparação entre as Duas Arquiteturas

As duas versões implementam as mesmas regras, expõem as mesmas rotas e passam pelos mesmos cenários de teste. Isso permitiu medir a diferença em vez de supô-la. As medições foram feitas na mesma máquina, com o monolito e os microsserviços no ar ao mesmo tempo e o mesmo MySQL. Os números e o método estão em [evidencias/testes.md](evidencias/testes.md), seção 6.

### Resumo das medições

| Medida | Monolito | Microsserviços |
|---|---|---|
| Processos para o sistema funcionar | 1 (+ MySQL) | 7 (+ MySQL) |
| Inicialização | 9,7 s | 9,4 a 30,1 s por processo; sistema disponível em cerca de 45 s |
| Memória (soma dos processos Java) | 349 MB | 2.917 MB (cerca de 8,4 vezes) |
| Consultar uma pessoa (mediana) | 11,1 ms | 30,6 ms |
| Listar contas a pagar do período (mediana) | 88,5 ms | 91,5 ms |
| Lançar título com rateio (mediana) | 36,2 ms | 60,6 ms |
| Relatório resumo (mediana) | 70,6 ms | 158,8 ms |
| Testes JUnit | 85 | 145 (em 5 suítes independentes) |

### Os aspectos pedidos pelo enunciado

**Complexidade de desenvolvimento.** Maior nos microsserviços. O que no monolito era uma chamada de método (`pessoaRepository.findById`) virou uma interface Feign, uma classe espelho do JSON, uma classe de integração com Retry, Circuit Breaker e dois fallbacks, e um conjunto de propriedades de resiliência. Cada serviço repete a estrutura básica (exceções, filtro de correlação, `pom.xml`, configuração). Em compensação, cada serviço é pequeno e fácil de entender isoladamente.

**Facilidade de manutenção.** Depende do tipo de mudança. Uma alteração dentro de um domínio — uma nova regra de cheque, por exemplo — fica mais fácil e mais segura: mexe em um projeto pequeno, roda uma suíte de testes pequena e reinicia um único processo. Uma alteração que atravessa serviços fica mais difícil. Mudar o formato da resposta do `pessoa-service`, por exemplo, obriga a ajustar a classe espelho em pagar e em receber, e no monolito o compilador apontaria todos os lugares afetados. Também há código duplicado de propósito (exceções, encargos, tabelas de domínio), que precisa ser mantido em mais de um lugar.

**Implantação da aplicação.** No monolito, um único `java -jar` (mais o banco). Nos microsserviços, sete processos que precisam subir em ordem — `naming-server` primeiro, `api-gateway` por último —, o que exigiu um script (`subir-microsservicos.ps1`). A vantagem é que cada serviço pode ser atualizado sem parar os outros: reiniciar o `relatorio-service` não interrompe o lançamento de títulos.

**Escalabilidade.** O ponto mais forte dos microsserviços. No monolito, para aguentar mais lançamentos, é preciso replicar a aplicação inteira, inclusive os cadastros, que quase não são usados. Nos microsserviços basta subir mais uma instância do `conta-pagar-service`: ela se registra no Eureka e o gateway passa a distribuir a carga entre as duas (`lb://`), sem nenhuma mudança de configuração — o mesmo que foi feito na Aula 10 com duas instâncias do `cambio-service`. O banco, por outro lado, continua sendo um servidor único.

**Gerenciamento de dados.** No monolito, a integridade era garantida pelo banco: chaves estrangeiras, transações envolvendo qualquer tabela, consultas com junção. Nos microsserviços, cada banco garante só os próprios dados. Entre serviços, a integridade passou para a aplicação (validação por REST antes de gravar) e foi preciso copiar dados (nome da pessoa, rótulo da categoria) e duplicar tabelas de domínio. Uma proteção se perdeu: excluir categoria em uso (item 12).

**Comunicação entre componentes.** No monolito, chamada de método: instantânea, sem falha parcial, com tipos verificados pelo compilador. Nos microsserviços, HTTP pela rede: cada chamada tem custo, pode falhar, pode demorar, e o contrato é o JSON. É a causa direta das diferenças de tempo medidas.

**Tratamento de falhas.** No monolito, o problema é mais simples, mas o impacto é total: ou a aplicação está no ar, ou nada funciona — um ponto único de falha. Nos microsserviços surgem as **falhas parciais**: um serviço pode estar fora enquanto os outros funcionam. Isso exigiu timeout, Retry, Circuit Breaker e fallback, mas trouxe um ganho real, medido: com o `plano-conta-service` fora do ar, títulos sem rateio continuaram sendo lançados e o cadastro de pessoas seguiu normal. O teste também revelou um efeito que só existe em sistema distribuído: logo após a queda de um serviço, o gateway responde 500 por até cerca de 90 s, enquanto o Eureka ainda o considera vivo.

**Monitoramento.** No monolito, um log e um processo. Nos microsserviços, sete logs. Acompanhar uma requisição só foi possível com o identificador de correlação, e saber o que está no ar exigiu o painel do Eureka e o Actuator de cada serviço (saúde, estado dos circuitos, limitadores). Sem essas ferramentas, diagnosticar um erro seria muito mais difícil do que no monolito.

**Desempenho.** Pior nos microsserviços, e a diferença tem causa conhecida. Toda requisição ganha um salto a mais (o gateway): consultar uma pessoa passou de 11,1 ms para 30,6 ms. Operações que dependem de outros serviços somam uma chamada HTTP por dependência: lançar um título com rateio (pessoa e categoria) foi de 36,2 ms para 60,6 ms; o relatório (pagar e receber) foi de 70,6 ms para 158,8 ms. A listagem do período, que usa só os dados copiados no próprio título, ficou praticamente igual (88,5 contra 91,5 ms). Isso confirma a decisão de copiar o nome da pessoa e o rótulo da categoria: se a listagem chamasse o `pessoa-service` para cada título, seria a operação mais lenta do sistema.

**Consistência das informações.** No monolito, consistência forte em tudo: a mudança do nome de uma pessoa aparece imediatamente em todos os títulos, porque é uma junção. Nos microsserviços, forte dentro de cada serviço e eventual nas cópias entre serviços. Nenhuma operação deixa dados pela metade (cada escrita é uma transação local, e as validações acontecem antes de gravar), mas o nome exibido em um título pode estar desatualizado.

**Custo operacional.** Bem maior nos microsserviços. A memória somada foi 8,4 vezes a do monolito (2.917 MB contra 349 MB) — cada serviço carrega a própria JVM e o próprio Spring. Há mais processos para iniciar, acompanhar e atualizar, e a infraestrutura (Eureka e gateway) não entrega nenhuma funcionalidade de negócio, mas precisa estar sempre no ar. Para um sistema do tamanho deste, com um único usuário, esse custo não se paga.

**Facilidade para evolução do sistema.** Melhor nos microsserviços, com uma condição. Um serviço novo — por exemplo, a conciliação bancária, que o livro não tem — entraria como mais um projeto, sem tocar nos existentes, apenas registrando-se no Eureka e ganhando uma rota no gateway. Cada serviço pode trocar de banco ou de versão de biblioteca sozinho. A condição é manter os contratos estáveis: mudar o JSON de um serviço exige coordenar quem o consome.

### Avaliação da equipe

Para o tamanho atual do sistema, **o monolito é a arquitetura mais adequada**: é mais rápido, mais barato, mais simples de implantar e garante a consistência pelo próprio banco. Os microsserviços passam a valer a pena quando aparecem as condições que os justificam: partes do sistema com cargas muito diferentes, equipes diferentes cuidando de partes diferentes, ou a necessidade de que uma falha em uma parte não pare as outras. A organização por domínio da primeira etapa foi o que tornou a migração possível com pouco retrabalho: a maior parte do código de negócio foi copiada sem alteração, e o trabalho se concentrou exatamente nas fronteiras entre os serviços.

---

## 19. Conclusão da Equipe

O projeto percorreu o caminho que o enunciado propõe: modernizar um sistema legado de 1999, primeiro como uma API monolítica bem organizada e depois como um conjunto de microsserviços, preservando as regras de negócio do livro nas duas versões.

A principal lição foi que **microsserviços não são uma divisão de pastas**. Separar o código levou pouco tempo, justamente porque o monolito já estava organizado por domínio. O trabalho de verdade apareceu nas fronteiras. O que era chave estrangeira virou chamada de rede. O que era junção virou cópia de dado. O que era uma exceção virou uma falha parcial que pode demorar, ser repetida ou não responder. Cada uma dessas mudanças exigiu uma decisão explícita — sobre consistência, sobre o que fazer quando o outro serviço não responde, sobre o que pode e o que não pode ser repetido —, que no monolito simplesmente não existia.

A segunda lição foi o valor de medir. A intuição dizia que os microsserviços seriam "um pouco mais lentos"; as medições mostraram quanto e por quê. A diferença está exatamente nas operações que cruzam serviços, e a listagem, que usa dados copiados, praticamente não mudou. Do mesmo modo, os testes de queda mostraram na prática o que as Aulas 12 e 14 explicaram: sem Circuit Breaker, cada chamada a um serviço morto custaria segundos; com ele, 17 ms.

A terceira foi sobre escopo. A equipe considerou mensageria, transações distribuídas e chave de idempotência, e optou por ficar com o que a disciplina ensinou — Feign, Eureka, Gateway, Resilience4j — e usá-lo bem, justificando cada escolha e registrando as limitações que ela traz.

Por fim, a comparação mostrou que nenhuma das duas arquiteturas é melhor em absoluto. O monolito ganhou em desempenho, custo e simplicidade; os microsserviços ganharam em isolamento de falhas, escalabilidade por parte e independência de evolução. Para o sistema de contas a pagar e a receber de uma organização pequena, o monolito bem organizado é a escolha certa. A experiência de migrá-lo deixou claro em que momento essa resposta mudaria.
