# Diagramas — Monolito e Microsserviços

Diagramas em Mermaid, renderizados automaticamente pelo GitHub. Ficam versionados junto do código para que continuem corretos quando o sistema mudar.

O enunciado pede, para os dois sistemas, os diagramas de classes, componentes, pacotes, casos de uso, sequência e DER, além do modelo de domínio e das arquiteturas.

| Diagrama | Monolito (Parte 1) | Microsserviços (Parte 2) |
|---|---|---|
| Modelo de domínio / Classes | [1](#1-modelo-de-domínio--diagrama-de-classes) | [13](#13-diagramas-de-classes) |
| DER | [2](#2-der--modelo-entidade-relacionamento) | [17](#17-der--um-banco-por-serviço) |
| Pacotes | [3](#3-diagrama-de-pacotes) | [12](#12-diagrama-de-pacotes) |
| Arquitetura | [4](#4-arquitetura-monolítica) | [9](#9-arquitetura-de-microsserviços) |
| Casos de uso | [5](#5-casos-de-uso) | [14](#14-casos-de-uso) |
| Sequência | [6](#6-diagrama-de-sequência--registrar-pagamento), [7](#7-diagrama-de-sequência--despesa-vira-título-rn03) | [15](#15-diagrama-de-sequência--lançar-título-a-pagar-com-rateio), [16](#16-diagrama-de-sequência--relatório-resumo) |
| Componentes | [8](#8-diagrama-de-componentes) | [11](#11-diagrama-de-componentes) |
| Comunicação entre os serviços | — | [10](#10-comunicação-entre-os-serviços) |

---

# Parte 1 — Arquitetura Monolítica

Diagramas da primeira entrega. O código está em [`backend/monolito/`](../monolito/).

---

## 1. Modelo de Domínio / Diagrama de Classes

Atende aos itens *modelo de domínio* e *diagrama de classes* exigidos pelo enunciado.

```mermaid
classDiagram
    class Pessoa {
        +Long id
        +String nome
        +String documento
        +Boolean ativo
        +temPapel(codigo) boolean
    }
    class Papel {
        +String codigo
        +String descricao
    }
    class Endereco {
        +String logradouro
        +String cep
        +Boolean principal
    }
    class Telefone {
        +String numero
        +String ramal
        +String tipo
    }
    class Cidade {
        +String nome
        +String uf
    }
    class PlanoConta {
        +String codigo
        +String descricao
        +Boolean consolidada
        +aceitaLancamento() boolean
    }
    class ContaPagar {
        +String numeroTitulo
        +BigDecimal valor
        +LocalDate vencimento
        +saldoDevedor() BigDecimal
        +quitado() boolean
    }
    class ContaReceber {
        +String numeroTitulo
        +BigDecimal valor
        +LocalDate vencimento
        +saldoDevedor() BigDecimal
    }
    class Pagamento {
        +LocalDate dataPagamento
        +BigDecimal valorPago
    }
    class Recebimento {
        +LocalDate dataRecebimento
        +BigDecimal valorRecebido
    }
    class RateioContaPagar {
        +BigDecimal valor
    }
    class Despesa {
        +String descricao
        +BigDecimal valorPrevisto
        +LocalDate previsaoPagamento
        +realizada() boolean
    }

    Pessoa "*" -- "*" Papel : exerce
    Pessoa "1" --> "*" Endereco
    Pessoa "1" --> "*" Telefone
    Endereco "*" --> "1" Cidade
    PlanoConta "1" --> "*" PlanoConta : superior
    Pessoa "1" --> "*" ContaPagar : fornecedor
    Pessoa "1" --> "*" ContaReceber : cliente
    ContaPagar "1" --> "*" Pagamento
    ContaReceber "1" --> "*" Recebimento
    ContaPagar "1" --> "*" RateioContaPagar
    RateioContaPagar "*" --> "1" PlanoConta
    Despesa "*" --> "1" PlanoConta
    Despesa "0..1" --> "1" ContaPagar : gera
```

---

## 2. DER — Modelo Entidade-Relacionamento

```mermaid
erDiagram
    PESSOA ||--o{ ENDERECO : possui
    PESSOA ||--o{ TELEFONE : possui
    PESSOA }o--o{ PAPEL : "pessoa_papel"
    CIDADE ||--o{ ENDERECO : localiza

    PLANO_CONTA ||--o{ PLANO_CONTA : "superior_id"

    PESSOA ||--o{ CONTA_PAGAR : fornece
    TIPO_TITULO ||--o{ CONTA_PAGAR : classifica
    SITUACAO_CONTA ||--o{ CONTA_PAGAR : estado
    CONTA_PAGAR ||--o{ RATEIO_CONTA_PAGAR : rateia
    PLANO_CONTA ||--o{ RATEIO_CONTA_PAGAR : categoriza
    CONTA_PAGAR ||--o{ PAGAMENTO : quitado_por
    FORMA_PAGAMENTO ||--o{ PAGAMENTO : meio

    PESSOA ||--o{ CONTA_RECEBER : "é cliente"
    TIPO_TITULO ||--o{ CONTA_RECEBER : classifica
    SITUACAO_CONTA ||--o{ CONTA_RECEBER : estado
    CONTA_RECEBER ||--o{ RATEIO_CONTA_RECEBER : rateia
    PLANO_CONTA ||--o{ RATEIO_CONTA_RECEBER : categoriza
    CONTA_RECEBER ||--o{ RECEBIMENTO : quitado_por
    FORMA_PAGAMENTO ||--o{ RECEBIMENTO : meio

    PLANO_CONTA ||--o{ DESPESA : categoriza
    CONTA_PAGAR |o--|| DESPESA : "origina-se de"

    BANCO ||--o{ AGENCIA : possui
    AGENCIA ||--o{ CONTA_CORRENTE : mantem

    CARTORIO ||--o{ REMESSA_CARTORIO : recebe
    CONTA_RECEBER ||--o| REMESSA_CARTORIO : "vai a protesto"

    PLANO_CONTA ||--o{ LANCAMENTO : "credito"
    PLANO_CONTA ||--o{ LANCAMENTO : "debito"
    LANCAMENTO ||--o{ DESPESA : contabiliza
    LANCAMENTO ||--o{ CONTA_PAGAR : contabiliza
    LANCAMENTO ||--o{ CONTA_RECEBER : contabiliza

    PESSOA ||--o{ CHEQUE_PRE_DATADO : emite
    CONTA_CORRENTE ||--o{ CHEQUE_PRE_DATADO : sacado_contra
    CONTA_RECEBER ||--o{ CHEQUE_PRE_DATADO : garante
```

**Cobertura do livro:** as 13 tabelas do `Cliente.db` ao `RemessaCartorio.db` estão representadas. O sistema tem 24 tabelas porque o modelo original foi normalizado — endereços, telefones, papéis, rateios e as tabelas de domínio não existiam no Paradox.

**Normalização aplicada:**

| Forma | Violação no modelo do livro | Correção |
|---|---|---|
| 1FN | `Telefone`, `Ramal`, `Fax` como colunas lado a lado | Tabela `telefone` (1:N) |
| 1FN | Endereço achatado na linha do cliente | Tabela `endereco` (1:N) |
| 2FN | — | `rateio_*` guarda o valor que depende do par (título, categoria) |
| 3FN | `Cidade` e `Estado` na linha do cliente (UF depende da cidade) | Tabela `cidade` |
| 3FN | Tipo e situação como texto na própria conta | Tabelas de domínio |

---

## 3. Diagrama de Pacotes

```mermaid
flowchart TD
    subgraph apresentacao["Apresentação"]
        C1[pessoa.Controller]
        C2[planoconta.Controller]
        C3[contapagar.Controller]
        C4[contareceber.Controller]
        C5[despesa.Controller]
        C6[relatorio.Controller]
        C7[banco.Controller]
        C8[cartorio.Controller]
        C9[lancamento.Controller]
        C10[cheque.Controller]
    end

    subgraph negocio["Negócio"]
        S1[pessoa.Service]
        S2[planoconta.Service]
        S3[contapagar.Service]
        S4[contareceber.Service]
        S5[despesa.Service]
        S6[relatorio.Service]
        S7[banco.Service]
        S8[cartorio.Service]
        S9[lancamento.Service]
        S10[cheque.Service]
        EN[shared.encargo<br/>Strategy]
    end

    subgraph persistencia["Persistência"]
        R1[(Repositories)]
    end

    subgraph transversal["Transversal"]
        EX[shared.exception]
        DO[dominio]
    end

    C1 --> S1
    C2 --> S2
    C3 --> S3
    C4 --> S4
    C5 --> S5
    C6 --> S6
    C7 --> S7
    C8 --> S8
    C9 --> S9
    C10 --> S10

    S8 --> S4
    S10 --> S7
    S10 --> S4

    S3 --> EN
    S4 --> EN
    S5 --> S3
    S6 --> R1

    S1 --> R1
    S2 --> R1
    S3 --> R1
    S4 --> R1
    S7 --> R1
    S8 --> R1
    S9 --> R1
    S10 --> R1

    S1 -.-> EX
    S3 -.-> EX
    S3 -.-> DO
    S4 -.-> DO

    MYSQL[(MySQL)]
    R1 --> MYSQL
```

> **Observação relevante para a etapa 2:** `contapagar` e `contareceber` **não dependem um do outro**. É essa independência que permite recortá-los em serviços separados.

---

## 4. Arquitetura Monolítica

```mermaid
flowchart LR
    CLI[Cliente HTTP<br/>Postman]

    subgraph app["Aplicação Spring Boot — processo único"]
        direction TB
        WEB[Camada REST<br/>Controllers]
        SRV[Camada de Negócio<br/>Services + Strategy]
        REP[Camada de Dados<br/>Repositories JPA]
        WEB --> SRV --> REP
    end

    DB[(MySQL 8.4<br/>contêiner Docker)]
    FLY[Flyway<br/>migrations]

    CLI -->|JSON| WEB
    REP -->|JDBC| DB
    FLY -.->|cria o schema na inicialização| DB
```

---

## 5. Casos de Uso

```mermaid
flowchart LR
    OPER([Operador<br/>Financeiro])

    UC1[Cadastrar cliente<br/>ou fornecedor]
    UC2[Manter plano<br/>de contas]
    UC3[Lançar título<br/>a pagar]
    UC4[Lançar título<br/>a receber]
    UC5[Simular valor<br/>devido]
    UC6[Registrar<br/>pagamento]
    UC7[Registrar<br/>recebimento]
    UC8[Cadastrar<br/>despesa prevista]
    UC9[Gerar título<br/>da despesa]
    UC10[Consultar<br/>relatórios]
    UC11[Cancelar<br/>título]
    UC12[Manter bancos,<br/>agências e contas]
    UC13[Manter<br/>cartórios]
    UC14[Enviar título<br/>a protesto]
    UC15[Registrar protesto<br/>e baixa]
    UC16[Registrar cheque<br/>pré-datado]
    UC17[Movimentar<br/>cheque]
    UC18[Lançar na<br/>contabilidade]

    OPER --> UC1
    OPER --> UC2
    OPER --> UC3
    OPER --> UC4
    OPER --> UC5
    OPER --> UC6
    OPER --> UC7
    OPER --> UC8
    OPER --> UC9
    OPER --> UC10
    OPER --> UC11

    OPER --> UC12
    OPER --> UC13
    OPER --> UC14
    OPER --> UC15
    OPER --> UC16
    OPER --> UC17
    OPER --> UC18

    UC3 -.->|requer| UC1
    UC3 -.->|requer| UC2
    UC6 -.->|inclui| UC5
    UC9 -.->|inclui| UC3
    UC14 -.->|requer| UC13
    UC14 -.->|requer| UC4
    UC16 -.->|requer| UC12
    UC18 -.->|requer| UC2
```

---

## 6. Diagrama de Sequência — Registrar pagamento

O fluxo mais importante do sistema, e o que melhor mostra o padrão Strategy em ação.

```mermaid
sequenceDiagram
    actor U as Operador
    participant C as ContaPagarController
    participant S as ContaPagarService
    participant R as ContaPagarRepository
    participant CA as CalculadoraEncargos
    participant D as DescontoPorPontualidade
    participant J as JurosPorAtraso
    participant DB as MySQL

    U->>C: POST /contas-pagar/1/pagamento
    C->>C: valida o corpo (@Valid)
    C->>S: quitar(1, request)

    Note over S: abre transação (proxy do Spring)

    S->>R: findById(1)
    R->>DB: SELECT
    DB-->>R: título
    R-->>S: ContaPagar

    alt título cancelado ou já quitado
        S-->>C: NegocioException
        C-->>U: 422 REGRA_NEGOCIO
    end

    S->>CA: calcular(título, dataPagamento)
    CA->>D: calcular(...)
    D-->>CA: desconto disponível, se no prazo
    CA->>J: calcular(...)
    J-->>CA: juros por dia de atraso
    CA-->>S: Encargos(desconto, acréscimo)

    S->>S: valorDevido = saldo - desconto + juros
    S->>S: cria Pagamento e define a situação

    S->>R: save(conta)
    R->>DB: INSERT pagamento + UPDATE conta

    Note over S: confirma a transação

    S-->>C: ContaPagarResponse
    C-->>U: 200 OK
```

---

## 7. Diagrama de Sequência — Despesa vira título (RN03)

```mermaid
sequenceDiagram
    actor U as Operador
    participant DC as DespesaController
    participant DS as DespesaService
    participant CS as ContaPagarService
    participant DB as MySQL

    Note over U: A fatura chegou com valor diferente do previsto

    U->>DC: POST /despesas/1/gerar-titulo
    DC->>DS: gerarTitulo(1, request)
    DS->>DB: SELECT despesa

    alt despesa já realizada
        DS-->>DC: NegocioException
        DC-->>U: 422 "já gerou o título X"
    end

    DS->>DS: monta ContaPagarRequest<br/>rateio integral na categoria da despesa
    DS->>CS: lancarTitulo(request)

    Note over CS: reusa a RN04 — a pessoa<br/>precisa ser fornecedor

    CS->>DB: INSERT conta_pagar + rateio
    CS-->>DS: ContaPagar
    DS->>DB: UPDATE despesa SET conta_pagar_id
    DS-->>DC: DespesaResponse
    DC-->>U: 200 OK
```

---

## 8. Diagrama de Componentes

Mostra os componentes implantáveis da aplicação e as interfaces que cada um oferece e consome. Hoje todos vivem dentro do mesmo processo — é justamente isso que caracteriza o monolito.

```mermaid
flowchart TB
    subgraph externo["Fora da aplicação"]
        NAV[["Cliente HTTP<br/>Postman"]]
        MYSQL[("MySQL 8.4<br/>contêiner Docker")]
    end

    subgraph processo["Processo único — contas_pagar.jar"]
        direction TB

        API[["«component»<br/>API REST<br/>──────────<br/>oferece: HTTP/JSON"]]

        subgraph modulos["Componentes de negócio"]
            direction LR
            MP[["«component»<br/>Pessoas"]]
            MC[["«component»<br/>Plano de Contas"]]
            MPG[["«component»<br/>Contas a Pagar"]]
            MRC[["«component»<br/>Contas a Receber"]]
            MD[["«component»<br/>Despesas"]]
            MR[["«component»<br/>Relatórios"]]
            MB[["«component»<br/>Cadastro Bancário"]]
            MCT[["«component»<br/>Cartórios e Remessa"]]
            ML[["«component»<br/>Lançamento Contábil"]]
            MCH[["«component»<br/>Cheque Pré-Datado"]]
        end

        ENC[["«component»<br/>Cálculo de Encargos<br/>──────────<br/>oferece: PoliticaEncargo"]]
        ERR[["«component»<br/>Tratamento de Erros<br/>──────────<br/>oferece: ApiExceptionHandler"]]
        PER[["«component»<br/>Persistência<br/>──────────<br/>oferece: Repositories<br/>requer: JDBC"]]
        MIG[["«component»<br/>Migrations<br/>Flyway"]]
    end

    NAV -->|HTTP/JSON| API
    API --> MP & MC & MPG & MRC & MD & MR & MB & MCT & ML & MCH

    MPG -->|requer| ENC
    MRC -->|requer| ENC
    MD -->|requer| MPG
    MR -->|requer| PER

    MCT -->|requer| MRC
    MCH -->|requer| MB
    MCH -->|requer| MRC

    MP --> PER
    MC --> PER
    MPG --> PER
    MRC --> PER
    MB --> PER
    MCT --> PER
    ML --> PER
    MCH --> PER

    API -. erros .-> ERR
    PER -->|JDBC| MYSQL
    MIG -->|DDL na inicialização| MYSQL

    style processo fill:none,stroke-dasharray: 5 5
```

**Interfaces entre componentes:**

| Componente | Oferece | Requer |
|---|---|---|
| API REST | Endpoints HTTP/JSON | Componentes de negócio |
| Pessoas | `PessoaService` | Persistência |
| Plano de Contas | `PlanoContaService` | Persistência |
| Contas a Pagar | `ContaPagarService`, `lancarTitulo` | Cálculo de Encargos, Persistência |
| Contas a Receber | `ContaReceberService` | Cálculo de Encargos, Persistência |
| Despesas | `DespesaService` | **Contas a Pagar**, Persistência |
| Relatórios | `RelatorioService` | Persistência |
| Cálculo de Encargos | `PoliticaEncargo`, `CalculadoraEncargos` | — |
| Persistência | Interfaces `*Repository` | Driver JDBC |

**Duas leituras que valem para a segunda etapa:**

1. **Despesas depende de Contas a Pagar.** É a única dependência entre componentes de negócio, e é intencional — assim a RN04 não é duplicada. Na decomposição, essa chamada em memória vira uma chamada de rede, e passa a precisar de tratamento de falha.

2. **Contas a Pagar e Contas a Receber não se conhecem.** Podem virar serviços independentes sem nenhuma reescrita.

---

# Parte 2 — Arquitetura de Microsserviços

Diagramas da segunda entrega. O código está em [`backend/microsservicos/`](../microsservicos/); as decisões estão explicadas nos itens 9, 10, 12 e 13 da [DOCUMENTACAO.md](DOCUMENTACAO.md).

---

## 9. Arquitetura de Microsserviços

Sete processos independentes. O cliente só conhece o `api-gateway`; os serviços se encontram pelo nome, através do `naming-server` (Eureka). Cada serviço de negócio tem o próprio banco, todos no mesmo servidor MySQL do Docker. O `relatorio-service` não tem banco: consulta os serviços donos dos dados.

```mermaid
flowchart TB
    CLI["Cliente<br/>front-end React / Postman"]

    subgraph infra["Infraestrutura"]
        GW["api-gateway :9500<br/>rotas lb:// · CORS · X-Correlation-Id"]
        NS["naming-server :9000<br/>Eureka"]
    end

    subgraph negocio["Serviços de negócio"]
        PS["pessoa-service :8000"]
        PCS["plano-conta-service :8100"]
        CPS["conta-pagar-service :8200"]
        CRS["conta-receber-service :8300"]
        RS["relatorio-service :8400"]
    end

    subgraph mysql["MySQL 8.4 — Docker, porta 3307"]
        DBP[("pessoa_service")]
        DBPC[("plano_conta_service")]
        DBCP[("conta_pagar_service")]
        DBCR[("conta_receber_service")]
    end

    CLI -->|"HTTP /api/**"| GW
    GW -->|lb://| PS
    GW -->|lb://| PCS
    GW -->|lb://| CPS
    GW -->|lb://| CRS
    GW -->|lb://| RS

    PS --- DBP
    PCS --- DBPC
    CPS --- DBCP
    CRS --- DBCR

    GW -. "registra e consulta" .-> NS
    PS -. registra .-> NS
    PCS -. registra .-> NS
    CPS -. "registra e consulta" .-> NS
    CRS -. "registra e consulta" .-> NS
    RS -. "registra e consulta" .-> NS
```

---

## 10. Comunicação entre os Serviços

Quem chama quem, e por quê. Todas as chamadas entre serviços são REST síncronas por OpenFeign, localizadas pelo Eureka e protegidas por timeout, Retry e Circuit Breaker com fallback 503. O `X-Correlation-Id` criado no gateway acompanha a requisição em todos os saltos.

```mermaid
flowchart LR
    GW["api-gateway"]

    CPS["conta-pagar-service"]
    CRS["conta-receber-service"]
    RS["relatorio-service"]
    PS["pessoa-service"]
    PCS["plano-conta-service"]

    CPS -->|"GET /api/pessoas/{id}<br/>RN04: é fornecedor?"| PS
    CPS -->|"GET /api/plano-contas/{id}<br/>RN01: é analítica?"| PCS
    CRS -->|"GET /api/pessoas/{id}<br/>RN04 e RN15: é cliente?"| PS
    CRS -->|"GET /api/plano-contas/{id}<br/>RN01 no rateio"| PCS
    RS -->|"GET /api/contas-pagar?de&ate"| CPS
    RS -->|"GET /api/contas-receber?de&ate"| CRS

    GW -->|"/api/pessoas/**"| PS
    GW -->|"/api/plano-contas/** · /api/lancamentos/**"| PCS
    GW -->|"/api/contas-pagar/** · /api/despesas/**"| CPS
    GW -->|"/api/contas-receber/** · cheques · bancos · cartórios"| CRS
    GW -->|"/api/relatorios/**"| RS
```

| Chamada | Mecanismo | Se o serviço chamado estiver fora |
|---|---|---|
| conta-pagar → pessoa | `PessoaProxy` via `PessoaIntegracao` | Lançamento recusado com 503; nada gravado |
| conta-pagar → plano-conta | `PlanoContaProxy` via `PlanoContaIntegracao` | Lançamento **com rateio** e despesa recusados com 503; sem rateio continua funcionando |
| conta-receber → pessoa | `PessoaProxy` via `PessoaIntegracao` | Lançamento e cheque recusados com 503 |
| conta-receber → plano-conta | `PlanoContaProxy` via `PlanoContaIntegracao` | Lançamento com rateio recusado com 503 |
| relatório → pagar e receber | `ContaPagarProxy`, `ContaReceberProxy` | Relatório recusado com 503, para não exibir saldo incompleto |

---

## 11. Diagrama de Componentes

Cada serviço de negócio tem os mesmos componentes internos do monolito (REST, negócio, dados) e, quando depende de outro, um componente de integração formado pelo proxy Feign e pela proteção do Resilience4j.

```mermaid
flowchart TB
    subgraph gw["api-gateway"]
        ROT["Rotas<br/>ApiGatewayConfiguration"]
        COR["CorrelationIdFilter"]
    end

    subgraph cp["conta-pagar-service"]
        CPC["REST<br/>ContaPagarController · DespesaController"]
        CPN["Negócio<br/>ContaPagarService · DespesaService · CalculadoraEncargos"]
        CPR["Dados<br/>Repositories JPA"]
        CPI["Integração<br/>PessoaIntegracao · PlanoContaIntegracao<br/>Retry + Circuit Breaker + fallback"]
        CPX["Proxy Feign<br/>PessoaProxy · PlanoContaProxy"]
        CPC --> CPN --> CPR
        CPN --> CPI --> CPX
    end

    subgraph cr["conta-receber-service"]
        CRC["REST<br/>ContaReceber · Cheque · Banco · Cartorio Controllers"]
        CRN["Negócio<br/>ContaReceberService · ChequeService · BancoService · CartorioService"]
        CRR["Dados<br/>Repositories JPA"]
        CRI["Integração<br/>PessoaIntegracao · PlanoContaIntegracao"]
        CRX["Proxy Feign<br/>PessoaProxy · PlanoContaProxy"]
        CRC --> CRN --> CRR
        CRN --> CRI --> CRX
    end

    subgraph rs["relatorio-service"]
        RSC["REST<br/>RelatorioController"]
        RSN["Negócio<br/>RelatorioService"]
        RSI["Integração<br/>ContaPagarIntegracao · ContaReceberIntegracao"]
        RSX["Proxy Feign<br/>ContaPagarProxy · ContaReceberProxy"]
        RSC --> RSN --> RSI --> RSX
    end

    subgraph ps["pessoa-service"]
        PSC["REST<br/>PessoaController"] --> PSN["PessoaService"] --> PSR["Repositories"]
    end

    subgraph pc["plano-conta-service"]
        PCC["REST<br/>PlanoContaController · LancamentoController"] --> PCN["PlanoContaService · LancamentoService"] --> PCR["Repositories"]
    end

    ROT --> CPC
    ROT --> CRC
    ROT --> RSC
    ROT --> PSC
    ROT --> PCC
    CPX -->|HTTP| PSC
    CPX -->|HTTP| PCC
    CRX -->|HTTP| PSC
    CRX -->|HTTP| PCC
    RSX -->|HTTP| CPC
    RSX -->|HTTP| CRC
```

**Interfaces oferecidas e requeridas:**

| Serviço | Oferece (rotas) | Requer |
|---|---|---|
| pessoa-service | `/api/pessoas` | — |
| plano-conta-service | `/api/plano-contas`, `/api/lancamentos` | — |
| conta-pagar-service | `/api/contas-pagar`, `/api/despesas` | `GET /api/pessoas/{id}`, `GET /api/plano-contas/{id}` |
| conta-receber-service | `/api/contas-receber`, `/api/cheques`, `/api/bancos`, `/api/agencias`, `/api/contas-correntes`, `/api/cartorios`, `/api/remessas-cartorio` | `GET /api/pessoas/{id}`, `GET /api/plano-contas/{id}` |
| relatorio-service | `/api/relatorios/resumo`, `/api/relatorios/por-categoria`, `/api/relatorios/inadimplencia` | `GET /api/contas-pagar`, `GET /api/contas-receber` |

Cada serviço também oferece `/actuator/health` e os endpoints de estado do Resilience4j, acessados diretamente na porta do serviço.

---

## 12. Diagrama de Pacotes

Os pacotes de domínio vieram do monolito sem mudança de estrutura. Os pacotes novos (`proxy`, `response`, `integracao`) aparecem só nos serviços que dependem de outros. As setas tracejadas são dependências por HTTP, não por import.

```mermaid
flowchart LR
    subgraph ps["com.ifgoianomih.pessoa_service"]
        ps_pessoa["pessoa"]
        ps_dominio["dominio<br/>Papel, Cidade"]
        ps_shared["shared<br/>exception · CorrelationIdFilter"]
        ps_pessoa --> ps_dominio
        ps_pessoa --> ps_shared
    end

    subgraph pc["com.ifgoianomih.plano_conta_service"]
        pc_plano["planoconta"]
        pc_lanc["lancamento"]
        pc_shared["shared"]
        pc_lanc --> pc_plano
        pc_plano --> pc_shared
    end

    subgraph cp["com.ifgoianomih.conta_pagar_service"]
        cp_cp["contapagar"]
        cp_desp["despesa"]
        cp_dom["dominio<br/>situação, tipo, forma"]
        cp_enc["shared.encargo<br/>Strategy"]
        cp_int["integracao"]
        cp_proxy["proxy"]
        cp_resp["response"]
        cp_desp --> cp_cp
        cp_cp --> cp_dom
        cp_cp --> cp_enc
        cp_cp --> cp_int
        cp_desp --> cp_int
        cp_int --> cp_proxy
        cp_proxy --> cp_resp
    end

    subgraph cr["com.ifgoianomih.conta_receber_service"]
        cr_cr["contareceber"]
        cr_ch["cheque"]
        cr_ca["cartorio"]
        cr_bc["banco"]
        cr_int["integracao"]
        cr_proxy["proxy"]
        cr_ch --> cr_bc
        cr_ch --> cr_cr
        cr_ca --> cr_cr
        cr_cr --> cr_int
        cr_ch --> cr_int
        cr_int --> cr_proxy
    end

    subgraph rs["com.ifgoianomih.relatorio_service"]
        rs_rel["relatorio"]
        rs_int["integracao"]
        rs_proxy["proxy"]
        rs_rel --> rs_int --> rs_proxy
    end

    cp_proxy -. HTTP .-> ps_pessoa
    cp_proxy -. HTTP .-> pc_plano
    cr_proxy -. HTTP .-> ps_pessoa
    cr_proxy -. HTTP .-> pc_plano
    rs_proxy -. HTTP .-> cp_cp
    rs_proxy -. HTTP .-> cr_cr
```

---

## 13. Diagramas de Classes

As entidades são as do monolito. A diferença está nas fronteiras: onde havia uma associação com `Pessoa` ou `PlanoConta`, agora há o id e uma cópia dos dados exibidos (`pessoaNome`, `pessoaDocumento`, `categoria`).

### pessoa-service e plano-conta-service

```mermaid
classDiagram
    class Pessoa {
        Long id
        String nome
        String documento
        String inscricaoEstadual
        String email
        String contato
        Boolean ativo
        String condicaoPagamento
        String descontoNegociado
        Integer prazoEntregaDias
        String vendedor
        LocalDateTime criadoEm
    }
    class Papel {
        Long id
        String codigo
        String descricao
    }
    class Endereco {
        Long id
        String logradouro
        String numero
        String complemento
        String bairro
        String cep
        Boolean principal
    }
    class Telefone {
        Long id
        String numero
        String ramal
        String tipo
    }
    class Cidade {
        Long id
        String nome
        String uf
    }
    Pessoa "*" -- "*" Papel : papeis
    Pessoa "1" *-- "*" Endereco
    Pessoa "1" *-- "*" Telefone
    Endereco "*" --> "1" Cidade

    class PlanoConta {
        Long id
        String codigo
        String descricao
        Boolean consolidada
        +aceitaLancamento() boolean
    }
    class Lancamento {
        Long id
        BigDecimal valor
        String descricao
        LocalDate data
        String status
    }
    PlanoConta "0..1" <-- "*" PlanoConta : superior
    Lancamento "*" --> "1" PlanoConta : contaCredito
    Lancamento "*" --> "1" PlanoConta : contaDebito
```

### conta-pagar-service

```mermaid
classDiagram
    class ContaPagar {
        Long id
        String numeroTitulo
        Long pessoaId
        String pessoaNome
        String pessoaDocumento
        BigDecimal valor
        LocalDate emissao
        LocalDate vencimento
        BigDecimal desconto
        LocalDate validadeDesconto
        BigDecimal acrescimoDia
        String observacao
        +saldoDevedor() BigDecimal
        +totalPago() BigDecimal
    }
    class RateioContaPagar {
        Long id
        Long planoContaId
        String categoria
        BigDecimal valor
    }
    class Pagamento {
        Long id
        LocalDate dataPagamento
        BigDecimal valorPago
        BigDecimal descontoAplicado
        BigDecimal acrescimoAplicado
    }
    class Despesa {
        Long id
        Long planoContaId
        String categoria
        String descricao
        BigDecimal valorPrevisto
        LocalDate previsaoPagamento
        +realizada() boolean
    }
    class TituloQuitavel {
        <<interface>>
    }
    class TipoTitulo
    class SituacaoConta
    class FormaPagamento

    ContaPagar ..|> TituloQuitavel
    ContaPagar "1" *-- "*" RateioContaPagar
    ContaPagar "1" *-- "*" Pagamento
    ContaPagar "*" --> "1" TipoTitulo
    ContaPagar "*" --> "1" SituacaoConta
    Pagamento "*" --> "1" FormaPagamento
    Despesa "0..1" --> "0..1" ContaPagar : gerou

    class ContaPagarService
    class PessoaIntegracao {
        +buscar(Long id) PessoaResponse
        +pessoaIndisponivel(Long id, Exception ex)
    }
    class PlanoContaIntegracao {
        +buscar(Long id) PlanoContaResponse
    }
    class PessoaProxy {
        <<FeignClient pessoa-service>>
        +buscar(Long id) PessoaResponse
    }
    class PlanoContaProxy {
        <<FeignClient plano-conta-service>>
        +buscar(Long id) PlanoContaResponse
    }
    class PessoaResponse {
        <<record>>
        Long id
        String nome
        String documento
        Boolean ativo
        List~String~ papeis
    }
    class PlanoContaResponse {
        <<record>>
        Long id
        String codigo
        String descricao
        Boolean consolidada
    }
    ContaPagarService --> PessoaIntegracao
    ContaPagarService --> PlanoContaIntegracao
    PessoaIntegracao --> PessoaProxy
    PlanoContaIntegracao --> PlanoContaProxy
    PessoaProxy ..> PessoaResponse
    PlanoContaProxy ..> PlanoContaResponse
```

### conta-receber-service

```mermaid
classDiagram
    class ContaReceber {
        Long id
        String numeroTitulo
        Long pessoaId
        String pessoaNome
        String pessoaDocumento
        BigDecimal valor
        LocalDate emissao
        LocalDate vencimento
        BigDecimal desconto
        LocalDate validadeDesconto
        BigDecimal acrescimoDia
    }
    class RateioContaReceber {
        Long id
        Long planoContaId
        String categoria
        BigDecimal valor
    }
    class Recebimento {
        Long id
        LocalDate dataRecebimento
        BigDecimal valorRecebido
        BigDecimal descontoAplicado
        BigDecimal acrescimoAplicado
    }
    class ChequePreDatado {
        Long id
        String numeroCheque
        Long pessoaId
        String pessoaNome
        LocalDate emissao
        LocalDate deposito
        BigDecimal valor
        String situacao
    }
    class Banco {
        Long id
        String codigo
        String nome
    }
    class Agencia {
        Long id
        String numero
        String nome
        String gerente
    }
    class ContaCorrente {
        Long id
        String numero
        String tipo
        BigDecimal limite
        Boolean ativa
    }
    class Cartorio {
        Long id
        String nome
        String contato
        String telefone
    }
    class RemessaCartorio {
        Long id
        LocalDate dataRemessa
        LocalDate dataProtesto
        LocalDate dataBaixa
    }
    ContaReceber "1" *-- "*" RateioContaReceber
    ContaReceber "1" *-- "*" Recebimento
    Banco "1" *-- "*" Agencia
    Agencia "1" *-- "*" ContaCorrente
    ChequePreDatado "*" --> "1" ContaCorrente
    ChequePreDatado "*" --> "0..1" ContaReceber : garante
    RemessaCartorio "*" --> "1" Cartorio
    RemessaCartorio "0..1" --> "1" ContaReceber : protesta
```

O `conta-receber-service` tem as mesmas classes de integração do `conta-pagar-service` (`PessoaIntegracao`, `PlanoContaIntegracao`, os dois proxies e os dois records de resposta).

### relatorio-service

```mermaid
classDiagram
    class RelatorioController {
        +resumo(LocalDate de, LocalDate ate)
        +porCategoria(LocalDate de, LocalDate ate)
        +inadimplencia()
    }
    class RelatorioService
    class ContaPagarIntegracao {
        +listar(LocalDate de, LocalDate ate) List~TituloResponse~
    }
    class ContaReceberIntegracao {
        +listar(LocalDate de, LocalDate ate) List~TituloResponse~
    }
    class ContaPagarProxy {
        <<FeignClient conta-pagar-service>>
    }
    class ContaReceberProxy {
        <<FeignClient conta-receber-service>>
    }
    class TituloResponse {
        <<record>>
        Long id
        String numeroTitulo
        String pessoaNome
        String situacao
        BigDecimal valor
        BigDecimal totalQuitado
        BigDecimal saldoDevedor
        LocalDate vencimento
        List~RateioResponse~ rateios
    }
    RelatorioController --> RelatorioService
    RelatorioService --> ContaPagarIntegracao
    RelatorioService --> ContaReceberIntegracao
    ContaPagarIntegracao --> ContaPagarProxy
    ContaReceberIntegracao --> ContaReceberProxy
    ContaPagarProxy ..> TituloResponse
    ContaReceberProxy ..> TituloResponse
```

`totalQuitado` lê tanto `totalPago` (contas a pagar) quanto `totalRecebido` (contas a receber), que é o nome do mesmo dado em cada serviço.

---

## 14. Casos de Uso

Os casos de uso são os mesmos do monolito; o diagrama mostra qual serviço atende cada um. As setas "consulta" são chamadas entre serviços que o operador não vê.

```mermaid
flowchart LR
    OPER([Operador<br/>Financeiro])

    subgraph ps["pessoa-service"]
        UC1[Cadastrar cliente<br/>ou fornecedor]
    end
    subgraph pc["plano-conta-service"]
        UC2[Manter plano<br/>de contas]
        UC18[Lançar na<br/>contabilidade]
    end
    subgraph cp["conta-pagar-service"]
        UC3[Lançar título<br/>a pagar]
        UC5[Simular valor<br/>devido]
        UC6[Registrar<br/>pagamento]
        UC8[Cadastrar<br/>despesa prevista]
        UC9[Gerar título<br/>da despesa]
        UC11[Cancelar<br/>título]
    end
    subgraph cr["conta-receber-service"]
        UC4[Lançar título<br/>a receber]
        UC7[Registrar<br/>recebimento]
        UC12[Manter bancos,<br/>agências e contas]
        UC13[Manter<br/>cartórios]
        UC14[Enviar título<br/>a protesto]
        UC16[Registrar cheque<br/>pré-datado]
    end
    subgraph rs["relatorio-service"]
        UC10[Consultar<br/>relatórios]
    end

    OPER --> UC1
    OPER --> UC2
    OPER --> UC18
    OPER --> UC3
    OPER --> UC5
    OPER --> UC6
    OPER --> UC8
    OPER --> UC9
    OPER --> UC11
    OPER --> UC4
    OPER --> UC7
    OPER --> UC12
    OPER --> UC13
    OPER --> UC14
    OPER --> UC16
    OPER --> UC10

    UC3 -.->|consulta| UC1
    UC3 -.->|consulta| UC2
    UC4 -.->|consulta| UC1
    UC4 -.->|consulta| UC2
    UC16 -.->|consulta| UC1
    UC9 -.->|inclui| UC3
    UC10 -.->|consulta| UC3
    UC10 -.->|consulta| UC4
```

---

## 15. Diagrama de Sequência — Lançar título a pagar com rateio

O caminho normal e o que acontece quando o `pessoa-service` está fora do ar. O `plano-conta-service` é consultado uma vez por categoria do rateio. Os tempos do bloco alternativo são os medidos (evidências, seção 3).

```mermaid
sequenceDiagram
    autonumber
    actor Op as Operador
    participant GW as api-gateway
    participant CP as conta-pagar-service
    participant PS as pessoa-service
    participant PC as plano-conta-service
    participant DB as conta_pagar_service (MySQL)

    Op->>GW: POST /api/contas-pagar
    Note over GW: gera X-Correlation-Id<br/>e localiza o serviço no Eureka
    GW->>CP: POST /api/contas-pagar (+ X-Correlation-Id)
    CP->>CP: valida campos, número único e datas

    alt pessoa-service no ar
        CP->>PS: GET /api/pessoas/{id} (Feign)
        PS-->>CP: 200 {nome, documento, ativo, papeis}
        CP->>CP: RN04 tem papel FORNECEDOR e está ativa?
        loop para cada categoria do rateio
            CP->>PC: GET /api/plano-contas/{id} (Feign)
            PC-->>CP: 200 {codigo, descricao, consolidada}
            CP->>CP: RN01 categoria analítica?
        end
        CP->>CP: RN12 soma do rateio = valor
        CP->>DB: INSERT conta_pagar + rateio (com pessoa_nome e categoria copiados)
        DB-->>CP: ok (transação local)
        CP-->>GW: 201 Created
        GW-->>Op: 201 Created
    else pessoa-service fora do ar, circuito fechado
        CP-xPS: tentativa 1 (conexão recusada)
        CP-xPS: tentativa 2, após 0,5 s
        CP-xPS: tentativa 3, após 1 s
        CP->>CP: fallback → ServicoIndisponivelException
        CP-->>GW: 503 SERVICO_INDISPONIVEL (cerca de 1,6 s)
        GW-->>Op: 503 — nada foi gravado
    else falhas acumuladas, circuito aberto
        CP->>CP: Circuit Breaker recusa sem chamar o pessoa-service
        CP-->>GW: 503 SERVICO_INDISPONIVEL (cerca de 17 ms)
        GW-->>Op: 503 — nada foi gravado
    end
```

---

## 16. Diagrama de Sequência — Relatório resumo

O `relatorio-service` monta o relatório na hora, consultando os dois serviços donos dos títulos. Se um deles não responde, o relatório inteiro é recusado.

```mermaid
sequenceDiagram
    autonumber
    actor Op as Operador
    participant GW as api-gateway
    participant RS as relatorio-service
    participant CP as conta-pagar-service
    participant CR as conta-receber-service

    Op->>GW: GET /api/relatorios/resumo?de&ate
    GW->>RS: GET /api/relatorios/resumo
    Note over RS: Bulkhead: no máximo 5 relatórios ao mesmo tempo
    RS->>CP: GET /api/contas-pagar?de&ate (Feign)
    CP-->>RS: 200 [títulos a pagar]
    alt conta-receber-service no ar
        RS->>CR: GET /api/contas-receber?de&ate (Feign)
        CR-->>RS: 200 [títulos a receber]
        RS->>RS: soma posições, ignora CANCELADA,<br/>calcula saldo projetado e realizado
        RS-->>GW: 200 resumo
        GW-->>Op: 200 resumo
    else conta-receber-service fora do ar
        RS-xCR: 3 tentativas falham
        RS->>RS: fallback: não monta relatório parcial
        RS-->>GW: 503 "...(conta-receber-service). O relatório não foi gerado..."
        GW-->>Op: 503
    end
```

---

## 17. DER — Um banco por serviço

Cada serviço tem o próprio banco. As linhas dentro de um mesmo banco são chaves estrangeiras reais. As **referências entre bancos** — `pessoa_id`, `plano_conta_id`, `lancamento_id` — são apenas **referências lógicas**: não existe FK, e a validade é conferida por REST antes de gravar. As colunas `pessoa_nome`, `pessoa_documento` e `categoria` são cópias feitas no lançamento (consistência eventual, item 12 da documentação). O `relatorio-service` não tem banco.

### pessoa_service

```mermaid
erDiagram
    PESSOA {
        bigint id PK
        varchar nome
        varchar documento UK "CPF ou CNPJ (o CGC do livro)"
        varchar inscricao_estadual
        varchar email
        varchar contato
        boolean ativo
        varchar condicao_pagamento
        varchar desconto_negociado
        int prazo_entrega_dias
        varchar vendedor
        datetime criado_em
    }
    PAPEL {
        bigint id PK
        varchar codigo UK
        varchar descricao
    }
    PESSOA_PAPEL {
        bigint pessoa_id PK, FK
        bigint papel_id PK, FK
    }
    ENDERECO {
        bigint id PK
        bigint pessoa_id FK
        bigint cidade_id FK
        varchar logradouro
        varchar cep
        boolean principal
    }
    TELEFONE {
        bigint id PK
        bigint pessoa_id FK
        varchar numero
        varchar tipo
    }
    CIDADE {
        bigint id PK
        varchar nome
        char uf
    }
    PESSOA ||--o{ PESSOA_PAPEL : tem
    PAPEL ||--o{ PESSOA_PAPEL : exercido_por
    PESSOA ||--o{ ENDERECO : possui
    PESSOA ||--o{ TELEFONE : possui
    CIDADE ||--o{ ENDERECO : localiza
```

### plano_conta_service

```mermaid
erDiagram
    PLANO_CONTA {
        bigint id PK
        varchar codigo UK
        varchar descricao
        bigint superior_id FK
        boolean consolidada
    }
    LANCAMENTO {
        bigint id PK
        bigint conta_credito_id FK
        bigint conta_debito_id FK
        decimal valor
        varchar descricao
        date data
        varchar status
    }
    PLANO_CONTA ||--o{ PLANO_CONTA : superior_id
    PLANO_CONTA ||--o{ LANCAMENTO : credito
    PLANO_CONTA ||--o{ LANCAMENTO : debito
```

### conta_pagar_service

```mermaid
erDiagram
    CONTA_PAGAR {
        bigint id PK
        varchar numero_titulo UK
        bigint pessoa_id "referência lógica ao pessoa-service"
        varchar pessoa_nome "cópia"
        varchar pessoa_documento "cópia"
        bigint tipo_titulo_id FK
        bigint situacao_id FK
        decimal valor
        date emissao
        date vencimento
        decimal desconto
        date validade_desconto
        decimal acrescimo_dia
        bigint lancamento_id "referência lógica ao plano-conta-service"
    }
    RATEIO_CONTA_PAGAR {
        bigint id PK
        bigint conta_pagar_id FK
        bigint plano_conta_id "referência lógica ao plano-conta-service"
        varchar categoria "cópia do rótulo"
        decimal valor
    }
    PAGAMENTO {
        bigint id PK
        bigint conta_pagar_id FK
        bigint forma_pagamento_id FK
        date data_pagamento
        decimal valor_pago
        decimal desconto_aplicado
        decimal acrescimo_aplicado
    }
    DESPESA {
        bigint id PK
        bigint plano_conta_id "referência lógica"
        varchar categoria "cópia do rótulo"
        varchar descricao
        decimal valor_previsto
        date previsao_pagamento
        bigint conta_pagar_id FK, UK
    }
    TIPO_TITULO {
        bigint id PK
        varchar codigo UK
    }
    SITUACAO_CONTA {
        bigint id PK
        varchar codigo UK
    }
    FORMA_PAGAMENTO {
        bigint id PK
        varchar codigo UK
    }
    CONTA_PAGAR ||--o{ RATEIO_CONTA_PAGAR : rateia
    CONTA_PAGAR ||--o{ PAGAMENTO : quitado_por
    CONTA_PAGAR |o--o| DESPESA : origina_se_de
    TIPO_TITULO ||--o{ CONTA_PAGAR : classifica
    SITUACAO_CONTA ||--o{ CONTA_PAGAR : estado
    FORMA_PAGAMENTO ||--o{ PAGAMENTO : meio
```

### conta_receber_service

```mermaid
erDiagram
    CONTA_RECEBER {
        bigint id PK
        varchar numero_titulo UK
        bigint pessoa_id "referência lógica ao pessoa-service"
        varchar pessoa_nome "cópia"
        varchar pessoa_documento "cópia"
        bigint tipo_titulo_id FK
        bigint situacao_id FK
        decimal valor
        date emissao
        date vencimento
        bigint lancamento_id "referência lógica"
    }
    RATEIO_CONTA_RECEBER {
        bigint id PK
        bigint conta_receber_id FK
        bigint plano_conta_id "referência lógica"
        varchar categoria "cópia do rótulo"
        decimal valor
    }
    RECEBIMENTO {
        bigint id PK
        bigint conta_receber_id FK
        bigint forma_pagamento_id FK
        date data_recebimento
        decimal valor_recebido
    }
    BANCO {
        bigint id PK
        varchar codigo UK
        varchar nome
    }
    AGENCIA {
        bigint id PK
        bigint banco_id FK
        varchar numero
        varchar nome
    }
    CONTA_CORRENTE {
        bigint id PK
        bigint agencia_id FK
        varchar numero
        varchar tipo
        decimal limite
        boolean ativa
    }
    CHEQUE_PRE_DATADO {
        bigint id PK
        varchar numero_cheque
        bigint pessoa_id "referência lógica ao pessoa-service"
        varchar pessoa_nome "cópia"
        bigint conta_corrente_id FK
        bigint conta_receber_id FK
        date emissao
        date deposito
        decimal valor
        varchar situacao
    }
    CARTORIO {
        bigint id PK
        varchar nome
    }
    REMESSA_CARTORIO {
        bigint id PK
        bigint cartorio_id FK
        bigint conta_receber_id FK
        date data_remessa
        date data_protesto
        date data_baixa
    }
    TIPO_TITULO {
        bigint id PK
        varchar codigo UK
    }
    SITUACAO_CONTA {
        bigint id PK
        varchar codigo UK
    }
    FORMA_PAGAMENTO {
        bigint id PK
        varchar codigo UK
    }
    CONTA_RECEBER ||--o{ RATEIO_CONTA_RECEBER : rateia
    CONTA_RECEBER ||--o{ RECEBIMENTO : quitado_por
    TIPO_TITULO ||--o{ CONTA_RECEBER : classifica
    SITUACAO_CONTA ||--o{ CONTA_RECEBER : estado
    FORMA_PAGAMENTO ||--o{ RECEBIMENTO : meio
    BANCO ||--o{ AGENCIA : possui
    AGENCIA ||--o{ CONTA_CORRENTE : mantem
    CONTA_CORRENTE ||--o{ CHEQUE_PRE_DATADO : sacado_contra
    CONTA_RECEBER ||--o{ CHEQUE_PRE_DATADO : garante
    CARTORIO ||--o{ REMESSA_CARTORIO : recebe
    CONTA_RECEBER ||--o| REMESSA_CARTORIO : vai_a_protesto
```

**Comparação com o DER do monolito (seção 2).** O modelo é o mesmo, dividido em quatro. As relações que cruzavam a fronteira de um serviço — título com pessoa, rateio com plano de contas, cheque com pessoa, título com lançamento — deixaram de ser chaves estrangeiras e viraram referências lógicas. As tabelas de domínio `tipo_titulo`, `situacao_conta` e `forma_pagamento` aparecem duplicadas em pagar e receber, com os mesmos códigos.
