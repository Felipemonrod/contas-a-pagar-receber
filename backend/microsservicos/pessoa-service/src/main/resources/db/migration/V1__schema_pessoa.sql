CREATE TABLE papel (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    codigo    VARCHAR(20) NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_papel_codigo UNIQUE (codigo)
) ENGINE = InnoDB;

CREATE TABLE cidade (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    nome VARCHAR(80) NOT NULL,
    uf   CHAR(2)     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cidade_nome_uf UNIQUE (nome, uf)
) ENGINE = InnoDB;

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

CREATE TABLE pessoa_papel (
    pessoa_id BIGINT NOT NULL,
    papel_id  BIGINT NOT NULL,
    PRIMARY KEY (pessoa_id, papel_id),
    CONSTRAINT fk_pessoa_papel_pessoa FOREIGN KEY (pessoa_id) REFERENCES pessoa (id) ON DELETE CASCADE,
    CONSTRAINT fk_pessoa_papel_papel  FOREIGN KEY (papel_id)  REFERENCES papel (id)
) ENGINE = InnoDB;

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

CREATE TABLE telefone (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    pessoa_id BIGINT      NOT NULL,
    numero    VARCHAR(20) NOT NULL,
    ramal     VARCHAR(6),
    tipo      VARCHAR(20) NOT NULL DEFAULT 'COMERCIAL',
    PRIMARY KEY (id),
    CONSTRAINT fk_telefone_pessoa FOREIGN KEY (pessoa_id) REFERENCES pessoa (id) ON DELETE CASCADE
) ENGINE = InnoDB;

ALTER TABLE pessoa
    ADD COLUMN condicao_pagamento VARCHAR(20) NULL COMMENT 'Condicao negociada de pagamento',
    ADD COLUMN desconto_negociado VARCHAR(20) NULL COMMENT 'Desconto acordado com o fornecedor',
    ADD COLUMN prazo_entrega_dias INT          NULL COMMENT 'Prazo de entrega em dias',
    ADD COLUMN vendedor           VARCHAR(50)  NULL COMMENT 'Contato comercial no fornecedor';

ALTER TABLE pessoa
    ADD CONSTRAINT ck_pessoa_prazo_entrega CHECK (prazo_entrega_dias IS NULL OR prazo_entrega_dias >= 0);
