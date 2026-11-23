# Sistema de Contas a Pagar e a Receber

Projeto Integrador — Instituto Federal Goiano, Campus Morrinhos.

O sistema informatiza o controle financeiro de uma organização. As funcionalidades e regras de negócio foram extraídas do livro **Delphi 4 — Contas a Pagar e a Receber**, de Kazuhiro Shiraishi e Pedro Luiz Côrtes (Editora Érica), adaptadas de uma aplicação desktop de 1999.

O repositório atende a duas disciplinas:

| Pasta | Disciplina | Tecnologias |
|---|---|---|
| [`backend/`](backend/) | Sistemas Distribuídos | Java 21, Spring Boot 4.1, Spring Cloud (Eureka, Gateway, OpenFeign), Resilience4j, MySQL 8.4, Flyway |
| [`frontend/`](frontend/) | Front-End | React 19, TypeScript, CSS, Vite |

---

## Como executar

### 1. Back-end

O back-end existe em duas versões, com as mesmas regras e as mesmas rotas. As duas usam o MySQL do Docker (porta 3307):

```bash
cd backend
docker compose up -d
```

**Microsserviços (2ª etapa, padrão do front-end).** Sete serviços, subidos em ordem pelo script:

```powershell
cd backend/microsservicos
.\subir-microsservicos.ps1
```

A API fica em `http://localhost:9500/api` (api-gateway). Passo a passo completo em [`backend/microsservicos/README.md`](backend/microsservicos/README.md).

**Monolito (1ª etapa).**

```bash
cd backend/monolito
mvnw.cmd spring-boot:run
```

Sobe em `http://localhost:8080`. O Flyway cria o schema e carrega os dados de domínio na primeira execução.

### 2. Front-end

```bash
cd frontend
npm install
npm run dev
```

Sobe em `http://localhost:5173` e usa o api-gateway dos microsserviços. Para usar o monolito, suba com `VITE_API_URL=http://localhost:8080/api` (ver [`frontend/README.md`](frontend/README.md)).

> Os dois precisam estar no ar para as telas integradas funcionarem.

### 3. Testar a API pelo Postman

Importe a coleção da versão que estiver no ar — [`Projeto-CPR-microsservicos.postman_collection.json`](backend/docs/Projeto-CPR-microsservicos.postman_collection.json) (gateway, porta 9500) ou [`Projeto-CPR.postman_collection.json`](backend/docs/Projeto-CPR.postman_collection.json) (monolito, porta 8080) — e use o *Run collection*. São 58 requisições em ordem de execução, cada uma verificando o próprio retorno. As pastas são independentes entre si, mas a ordem importa dentro de cada uma: a primeira requisição guarda o id que as seguintes usam.

Com o banco recém-criado as 58 passam. Para repetir a execução do zero:

```bash
cd backend
docker compose down -v && docker compose up -d
```

---

## Documentação

| Documento | Conteúdo |
|---|---|
| [backend/docs/CONTRATO-API.md](backend/docs/CONTRATO-API.md) | **Contrato da API** — endpoints, exemplos reais, regras de negócio |
| [backend/docs/Projeto-CPR.postman_collection.json](backend/docs/Projeto-CPR.postman_collection.json) | Coleção do Postman — 58 requisições prontas para executar (monolito) |
| [backend/docs/Projeto-CPR-microsservicos.postman_collection.json](backend/docs/Projeto-CPR-microsservicos.postman_collection.json) | A mesma coleção, apontando para o api-gateway |
| [backend/microsservicos/README.md](backend/microsservicos/README.md) | Como executar os microsserviços; cada serviço tem também o próprio README |
| [backend/docs/DOCUMENTACAO.md](backend/docs/DOCUMENTACAO.md) | Problema, regras, requisitos, arquitetura, persistência |
| [backend/docs/DIAGRAMAS.md](backend/docs/DIAGRAMAS.md) | Classes, componentes, pacotes, casos de uso, sequência, DER |
| [backend/docs/PADROES-DE-PROJETO.md](backend/docs/PADROES-DE-PROJETO.md) | Padrões usados, e os descartados com justificativa |
| [backend/docs/evidencias/testes.md](backend/docs/evidencias/testes.md) | Evidências dos testes executados |
| [frontend/docs/RELATORIO-IA.md](frontend/docs/RELATORIO-IA.md) | Registro do uso de IA no front-end |
| [frontend/docs/relatorio/RELATORIO.pdf](frontend/docs/relatorio/RELATORIO.pdf) | Relatório do trabalho de front-end |
| [backend/README.md](backend/README.md) | Instruções detalhadas do back-end |

---

## Estrutura

```
contas-a-pagar-receber/
├── backend/
│   ├── monolito/          1ª etapa: aplicação monolítica (Spring Boot)
│   ├── microsservicos/    2ª etapa: naming-server, api-gateway e 5 serviços
│   ├── docker/            script que cria os bancos no MySQL
│   ├── docs/              documentação, diagramas, evidências, Postman
│   └── docker-compose.yml
└── frontend/          Interface em React + TypeScript
    └── src/
```

Um único repositório Git cobre as duas partes. O histórico do back-end anterior à reorganização está preservado — use `git log --follow <arquivo>` para acompanhá-lo.
