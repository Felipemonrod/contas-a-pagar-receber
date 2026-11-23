# Padrões de Projeto Utilizados

Documento de apoio para o item "justificativa das decisões técnicas" e para a apresentação em vídeo.

A escolha foi por **usar os padrões que o problema pede**, e não por aplicar o catálogo inteiro. Padrão aplicado sem necessidade vira código que ninguém consegue justificar.

---

## 1. Padrões implementados explicitamente no código

### Strategy — cálculo de encargos
**Onde:** `shared/encargo/`

| Arquivo | Papel no padrão |
|---|---|
| `PoliticaEncargo` | Interface Strategy |
| `DescontoPorPontualidade` | Estratégia concreta — desconto dentro da validade (RN05) |
| `JurosPorAtraso` | Estratégia concreta — acréscimo por dia de atraso |
| `CalculadoraEncargos` | Contexto — aplica todas as estratégias e soma o resultado |

**Por que aqui:** as regras de desconto e juros são exatamente o tipo de coisa que muda. Para criar uma regra nova (multa fixa, carência, desconto por volume), basta escrever mais uma classe com `@Component` — o Spring a injeta automaticamente na lista e **nenhum código existente precisa ser alterado**.

Demonstração no vídeo: a mesma conta simulada em três datas devolve desconto, nada, ou juros, sem nenhum `if` no service.

### Service Layer — regras de negócio isoladas
**Onde:** `ContaPagarService`, `ContaReceberService`, `PessoaService`, `PlanoContaService`, `DespesaService`

O controller só trata HTTP, o repositório só fala com o banco, e toda a regra fica no meio. É o que permite que a mesma regra seja usada por uma API REST hoje e por um microsserviço na etapa 2.

### Facade — uma porta de entrada para operações compostas
**Onde:** `ContaPagarService.quitar()`

Um único método esconde do chamador: buscar o título, validar situação, buscar a forma de pagamento, acionar a calculadora de encargos, criar o registro de pagamento e atualizar a situação.

### DTO (Data Transfer Object)
**Onde:** `contapagar/dto/`, `contareceber/dto/`, `PessoaDtos`, `PlanoContaDtos`, `DespesaDtos`, `RelatorioDtos`

Separa o formato da API do formato do banco. Sem isso, mudar uma coluna quebraria o contrato com quem consome a API. Também é onde ficam as validações de entrada.

### Mapper (variação do Adapter)
**Onde:** `ContaPagarMapper`, `ContaReceberMapper`, `PessoaMapper`

Converte entidade em DTO num lugar só. Detalhe importante: a conversão acontece **dentro da transação**, no service — foi o que resolveu o `LazyInitializationException` que apareceu nos testes.

### Repository
**Onde:** todas as interfaces `*Repository`

Abstrai o acesso a dados. As consultas são derivadas do nome do método (`findByVencimentoBetweenOrderByVencimento`) — o Spring Data gera o SQL a partir do nome, sem escrever query.

---

## 2. Padrões que o Spring já aplica por baixo

Estes **não exigiram código adicional**, mas valem menção na apresentação porque explicam como o framework funciona.

| Padrão | Onde aparece |
|---|---|
| **Singleton** | Todo `@Component`, `@Service`, `@Repository` é instanciado uma única vez pelo container |
| **Proxy** | O `@Transactional` funciona porque o Spring embrulha o service num proxy que abre e fecha a transação em volta do método |
| **Proxy (lazy loading)** | O Hibernate devolve um proxy nas associações `LAZY`, carregando do banco só quando o dado é usado |
| **Factory** | O container é uma fábrica de beans — `BeanFactory` é literalmente o nome da interface |
| **Dependency Injection** | Todas as dependências chegam pelo construtor, nunca com `new` dentro da classe |
| **Front Controller** | O `DispatcherServlet` recebe toda requisição HTTP e roteia para o controller certo |
| **Template Method** | `JpaRepository` define o esqueleto das operações de persistência |

---

## 3. Padrões considerados e descartados

Registrar o que **não** foi usado é tão importante quanto o que foi — mostra que houve escolha, e não desconhecimento.

| Padrão | Por que não |
|---|---|
| **Observer** | Faria sentido para notificar outros módulos quando um título é quitado. No monólito não há quem escutar. Na etapa 1 a equipe previu usá-lo com eventos entre microsserviços; na etapa 2 a comunicação ficou síncrona (ver seção 5), e o relatório consulta os dados na hora em vez de ser notificado. |
| **Builder** | As entidades têm poucos campos obrigatórios e são construídas num lugar só. Traria verbosidade sem ganho. |
| **Decorator** | Nenhum comportamento precisa ser empilhado dinamicamente. |
| **Chain of Responsibility** | A `CalculadoraEncargos` chegou perto, mas as políticas são independentes e somadas — não há repasse em cadeia nem interrupção. Chamar de Strategy é mais honesto. |
| **State** | A situação do título (ABERTA → PARCIAL → PAGA) poderia virar máquina de estados, mas com 6 situações e transições simples isso só adicionaria classes. |
| **Singleton escrito à mão** | Seria um erro: o Spring já gerencia o ciclo de vida, e um singleton manual atrapalharia os testes. |

---

## 4. Decisões de modelagem (não são padrões GoF, mas contam como decisão técnica)

- **Cliente e Fornecedor unificados** em `Pessoa`, com o papel em N:N — elimina a duplicação que existia no livro, onde `Cliente.db` e `Fornecedor.db` tinham estruturas quase idênticas.
- **Situação como dado explícito**, e não derivada das datas como no livro original.
- **Quitação em tabela própria** (1:N), permitindo pagamento parcial — o livro tinha um único campo de data.
- **Exclusão lógica** de pessoa (`ativo = false`), porque o histórico de títulos depende da pessoa continuar existindo.
- **Despesa com vínculo opcional ao título** (1:1), para representar a previsão que ainda não se realizou.

---

## 5. Padrões da etapa 2 — microsserviços

Os padrões abaixo apareceram com a decomposição. Todos foram vistos nas Aulas 10 a 14 e estão aplicados no código em `backend/microsservicos/`.

### Service Registry e Service Discovery — Eureka
**Onde:** `naming-server` (servidor) e a dependência `eureka-client` em todos os outros.
**Problema:** com sete processos, guardar no código a porta de cada serviço tornaria impossível subir uma segunda instância ou mudar uma porta.
**Solução:** cada serviço se registra pelo nome; quem precisa dele pergunta ao Eureka. O `@FeignClient(name = "pessoa-service")` não tem URL.

### API Gateway (Facade para o cliente)
**Onde:** `api-gateway/.../configuration/ApiGatewayConfiguration.java`.
**Problema:** o cliente teria de conhecer cinco endereços e saber qual serviço atende cada rota.
**Solução:** um ponto único de entrada que esconde a divisão interna, como uma *Facade*: o front-end continua chamando `/api/contas-pagar` sem saber que existe um `conta-pagar-service`. O gateway também concentra o que é de todos — CORS e o identificador de correlação.

### Proxy — clientes Feign
**Onde:** `proxy/PessoaProxy`, `proxy/PlanoContaProxy` (pagar e receber), `proxy/ContaPagarProxy`, `proxy/ContaReceberProxy` (relatório).
**Problema:** o service precisa de dados que agora estão em outro processo.
**Solução:** uma interface que parece uma chamada local (`proxy.buscar(id)`) e que o Feign implementa como uma requisição HTTP. O nome `Proxy` segue a Aula 11 (`CambioProxy`).

### DTO espelho — pacote `response`
**Onde:** `response/PessoaResponse`, `response/PlanoContaResponse`, `response/TituloResponse`.
**Problema:** o serviço não pode importar as classes de outro serviço (são projetos separados).
**Solução:** um `record` com só os campos que interessam do JSON do outro serviço, como a classe `Cambio` copiada para o `book-service` na Aula 10.

### Circuit Breaker e Fallback
**Onde:** `integracao/PessoaIntegracao`, `integracao/PlanoContaIntegracao` e as equivalentes no relatório, com `@Retry` e `@CircuitBreaker` do Resilience4j (Aula 12).
**Problema:** se o serviço chamado cai, cada chamada esperaria o timeout, prendendo threads e propagando a falha.
**Solução:** depois de falhas suficientes o circuito abre e recusa as chamadas na hora; o *fallback* devolve uma resposta controlada (503 com mensagem clara). A classe de integração fica separada do service de propósito: as anotações funcionam por proxy, e uma chamada interna (`this.metodo()`) não passaria por ele — alerta feito na Aula 14.

### Bulkhead e Rate Limiter
**Onde:** `@Bulkhead(name = "consulta")` nas consultas por período e nos relatórios; `@RateLimiter(name = "insercao")` nas inserções (Aula 14).
**Problema:** uma rajada de consultas pesadas ou de inserções poderia ocupar o serviço inteiro.
**Solução:** o Bulkhead limita quantas consultas executam ao mesmo tempo (como os compartimentos estanques de um navio); o Rate Limiter limita quantas inserções entram por ciclo de tempo. As rejeições são traduzidas no `ApiExceptionHandler` para 503 e 429.

### Database per Service
**Onde:** um banco por serviço no MySQL do Docker (`docker/mysql-init`).
**Problema:** com um banco compartilhado, os serviços ficariam acoplados pelo schema — o "monólito distribuído".
**Solução:** cada serviço é dono das suas tabelas. Entre serviços, só ids e cópias de dados exibidos (detalhes no item 12 da documentação).

### Descartados na etapa 2

| Padrão | Por que não |
|---|---|
| **Saga / transação distribuída** | Nenhuma operação precisa gravar em dois serviços: a divisão foi feita para isso (despesa e título no mesmo serviço). |
| **Event-driven / Observer entre serviços** | Exigiria mensageria, que ficou fora do escopo da disciplina; o relatório consulta os dados na hora. |
| **Config Server** (Aula 9) | Nenhuma regra depende de mudar configuração em execução; seria mais um processo obrigatório na ordem de subida. |
