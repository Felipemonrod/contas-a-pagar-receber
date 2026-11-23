-- =====================================================================
-- pessoa-service - schema inicial.
--
-- Tabelas copiadas do V1 do monolito (backend/monolito), sem alterar
-- nenhum nome de coluna: clientes e fornecedores unificados em PESSOA,
-- papel N:N, enderecos e telefones 1:N, cidade em tabela propria (3FN).
--
-- Este banco (pessoa_service) pertence SO a este servico. Os outros
-- servicos guardam apenas o id da pessoa e perguntam por ela via REST.
-- =====================================================================

CREATE TABLE papel (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    codigo    VARCHAR(20) NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_papel_codigo UNIQUE (codigo)
) ENGINE = InnoDB;

-- 3FN: no livro, Cidade e Estado ficavam na propria linha do cliente.
-- Como UF depende funcionalmente da cidade (e nao do cliente), havia
-- dependencia transitiva. Cidade vira entidade propria.
CREATE TABLE cidade (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    nome VARCHAR(80) NOT NULL,
    uf   CHAR(2)     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cidade_nome_uf UNIQUE (nome, uf)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- 2. PESSOA
--    O livro tem Cliente.db e Fornecedor.db com estruturas quase iguais.
--    Unificadas em PESSOA; o papel (cliente/fornecedor) vira N:N, o que
--    elimina a gambiarra de um campo "tipo = AMBOS".
-- ---------------------------------------------------------------------

CREATE TABLE pessoa (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    nome               VARCHAR(100) NOT NULL,
    documento          VARCHAR(18)  NOT NULL,
    inscricao_estadual VARCHAR(15),
    email              VARCHAR(80),
    contato            VARCHAR(50),
    ativo              BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_pessoa_documento UNIQUE (documento)
) ENGINE = InnoDB;

-- >>> RELACIONAMENTO N:N <<<
-- Uma pessoa pode ser cliente e fornecedor ao mesmo tempo; um papel e
-- exercido por varias pessoas. 2FN: a tabela so tem a chave composta,
-- nenhum atributo depende de apenas parte dela.
CREATE TABLE pessoa_papel (
    pessoa_id BIGINT NOT NULL,
    papel_id  BIGINT NOT NULL,
    PRIMARY KEY (pessoa_id, papel_id),
    CONSTRAINT fk_pessoa_papel_pessoa FOREIGN KEY (pessoa_id) REFERENCES pessoa (id) ON DELETE CASCADE,
    CONSTRAINT fk_pessoa_papel_papel  FOREIGN KEY (papel_id)  REFERENCES papel (id)
) ENGINE = InnoDB;

-- >>> RELACIONAMENTO 1:N <<<
-- 1FN: o livro guardava um unico endereco achatado na linha do cliente.
-- Uma pessoa pode ter endereco comercial, de cobranca e de entrega.
CREATE TABLE endereco (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    pessoa_id   BIGINT       NOT NULL,
    cidade_id   BIGINT       NOT NULL,
    logradouro  VARCHAR(120) NOT NULL,
    numero      VARCHAR(10),
    complemento VARCHAR(60),
    bairro      VARCHAR(60),
    cep         VARCHAR(9),
    principal   BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT fk_endereco_pessoa FOREIGN KEY (pessoa_id) REFERENCES pessoa (id) ON DELETE CASCADE,
    CONSTRAINT fk_endereco_cidade FOREIGN KEY (cidade_id) REFERENCES cidade (id)
) ENGINE = InnoDB;

-- >>> RELACIONAMENTO 1:N <<<
-- 1FN: o livro tinha as colunas Telefone, Ramal, Fax e Internet lado a
-- lado - um grupo repetitivo classico. Vira uma linha por telefone.
CREATE TABLE telefone (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    pessoa_id BIGINT      NOT NULL,
    numero    VARCHAR(20) NOT NULL,
    ramal     VARCHAR(6),
    tipo      VARCHAR(20) NOT NULL DEFAULT 'COMERCIAL',
    PRIMARY KEY (id),
    CONSTRAINT fk_telefone_pessoa FOREIGN KEY (pessoa_id) REFERENCES pessoa (id) ON DELETE CASCADE
) ENGINE = InnoDB;


-- =====================================================================
-- Dados comerciais do fornecedor (livro, cap. 5, p. 72 - Fornecedor.db)
--
-- O Fornecedor.db do livro tem quatro campos que o Cliente.db nao tem:
-- Pagamento, Desconto, Entrega e Vendedor. Como cliente e fornecedor
-- foram unificados em PESSOA, eles entram aqui como colunas anulaveis:
-- so fazem sentido para quem tem o papel FORNECEDOR.
--
-- Mantidos com a semantica original do livro:
--   Pagamento -> texto livre, por ser condicao negociada ("30/60/90 dias")
--   Desconto  -> texto livre, pelo mesmo motivo ("5% a vista")
--   Entrega   -> numerico, o prazo em dias
--   Vendedor  -> nome do contato comercial
-- =====================================================================

ALTER TABLE pessoa
    ADD COLUMN condicao_pagamento VARCHAR(20) NULL COMMENT 'Condicao negociada de pagamento',
    ADD COLUMN desconto_negociado VARCHAR(20) NULL COMMENT 'Desconto acordado com o fornecedor',
    ADD COLUMN prazo_entrega_dias INT          NULL COMMENT 'Prazo de entrega em dias',
    ADD COLUMN vendedor           VARCHAR(50)  NULL COMMENT 'Contato comercial no fornecedor';

ALTER TABLE pessoa
    ADD CONSTRAINT ck_pessoa_prazo_entrega CHECK (prazo_entrega_dias IS NULL OR prazo_entrega_dias >= 0);
