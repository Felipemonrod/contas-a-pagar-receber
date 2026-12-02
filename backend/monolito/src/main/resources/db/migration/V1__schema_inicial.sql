CREATE TABLE papel (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    codigo    VARCHAR(20) NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_papel_codigo UNIQUE (codigo)
) ENGINE = InnoDB;

CREATE TABLE situacao_conta (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    codigo    VARCHAR(20) NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_situacao_codigo UNIQUE (codigo)
) ENGINE = InnoDB;

CREATE TABLE tipo_titulo (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    codigo    VARCHAR(30) NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_tipo_titulo_codigo UNIQUE (codigo)
) ENGINE = InnoDB;

CREATE TABLE forma_pagamento (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    codigo    VARCHAR(30) NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_forma_pagamento_codigo UNIQUE (codigo)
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

CREATE TABLE plano_conta (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    codigo      VARCHAR(18) NOT NULL,
    descricao   VARCHAR(60) NOT NULL,
    superior_id BIGINT,
    consolidada BOOLEAN     NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_plano_conta_codigo UNIQUE (codigo),
    CONSTRAINT fk_plano_conta_superior FOREIGN KEY (superior_id) REFERENCES plano_conta (id)
) ENGINE = InnoDB;

CREATE TABLE conta_pagar (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    numero_titulo     VARCHAR(20)   NOT NULL,
    pessoa_id         BIGINT        NOT NULL,
    tipo_titulo_id    BIGINT        NOT NULL,
    situacao_id       BIGINT        NOT NULL,
    valor             DECIMAL(14,2) NOT NULL,
    emissao           DATE          NOT NULL,
    vencimento        DATE          NOT NULL,
    desconto          DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    validade_desconto DATE,
    acrescimo_dia     DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    observacao        VARCHAR(255),
    criado_em         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_conta_pagar_titulo UNIQUE (numero_titulo),
    CONSTRAINT fk_conta_pagar_pessoa  FOREIGN KEY (pessoa_id)      REFERENCES pessoa (id),
    CONSTRAINT fk_conta_pagar_tipo    FOREIGN KEY (tipo_titulo_id) REFERENCES tipo_titulo (id),
    CONSTRAINT fk_conta_pagar_situacao FOREIGN KEY (situacao_id)   REFERENCES situacao_conta (id),
    CONSTRAINT ck_conta_pagar_valor   CHECK (valor > 0),
    CONSTRAINT ck_conta_pagar_datas   CHECK (vencimento >= emissao)
) ENGINE = InnoDB;

CREATE INDEX ix_conta_pagar_venc    ON conta_pagar (vencimento, situacao_id);
CREATE INDEX ix_conta_pagar_pessoa  ON conta_pagar (pessoa_id);

CREATE TABLE rateio_conta_pagar (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    conta_pagar_id BIGINT        NOT NULL,
    plano_conta_id BIGINT        NOT NULL,
    valor          DECIMAL(14,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_rateio_cp UNIQUE (conta_pagar_id, plano_conta_id),
    CONSTRAINT fk_rateio_cp_conta FOREIGN KEY (conta_pagar_id) REFERENCES conta_pagar (id) ON DELETE CASCADE,
    CONSTRAINT fk_rateio_cp_plano FOREIGN KEY (plano_conta_id) REFERENCES plano_conta (id),
    CONSTRAINT ck_rateio_cp_valor CHECK (valor > 0)
) ENGINE = InnoDB;

CREATE TABLE pagamento (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    conta_pagar_id     BIGINT        NOT NULL,
    forma_pagamento_id BIGINT        NOT NULL,
    data_pagamento     DATE          NOT NULL,
    valor_pago         DECIMAL(14,2) NOT NULL,
    desconto_aplicado  DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    acrescimo_aplicado DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    observacao         VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT fk_pagamento_conta FOREIGN KEY (conta_pagar_id)     REFERENCES conta_pagar (id) ON DELETE CASCADE,
    CONSTRAINT fk_pagamento_forma FOREIGN KEY (forma_pagamento_id) REFERENCES forma_pagamento (id),
    CONSTRAINT ck_pagamento_valor CHECK (valor_pago > 0)
) ENGINE = InnoDB;

CREATE INDEX ix_pagamento_data ON pagamento (data_pagamento);

CREATE TABLE conta_receber (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    numero_titulo     VARCHAR(20)   NOT NULL,
    pessoa_id         BIGINT        NOT NULL,
    tipo_titulo_id    BIGINT        NOT NULL,
    situacao_id       BIGINT        NOT NULL,
    valor             DECIMAL(14,2) NOT NULL,
    emissao           DATE          NOT NULL,
    vencimento        DATE          NOT NULL,
    desconto          DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    validade_desconto DATE,
    acrescimo_dia     DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    observacao        VARCHAR(255),
    criado_em         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_conta_receber_titulo UNIQUE (numero_titulo),
    CONSTRAINT fk_conta_receber_pessoa   FOREIGN KEY (pessoa_id)      REFERENCES pessoa (id),
    CONSTRAINT fk_conta_receber_tipo     FOREIGN KEY (tipo_titulo_id) REFERENCES tipo_titulo (id),
    CONSTRAINT fk_conta_receber_situacao FOREIGN KEY (situacao_id)    REFERENCES situacao_conta (id),
    CONSTRAINT ck_conta_receber_valor    CHECK (valor > 0),
    CONSTRAINT ck_conta_receber_datas    CHECK (vencimento >= emissao)
) ENGINE = InnoDB;

CREATE INDEX ix_conta_receber_venc   ON conta_receber (vencimento, situacao_id);
CREATE INDEX ix_conta_receber_pessoa ON conta_receber (pessoa_id);

CREATE TABLE rateio_conta_receber (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    conta_receber_id BIGINT        NOT NULL,
    plano_conta_id   BIGINT        NOT NULL,
    valor            DECIMAL(14,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_rateio_cr UNIQUE (conta_receber_id, plano_conta_id),
    CONSTRAINT fk_rateio_cr_conta FOREIGN KEY (conta_receber_id) REFERENCES conta_receber (id) ON DELETE CASCADE,
    CONSTRAINT fk_rateio_cr_plano FOREIGN KEY (plano_conta_id)   REFERENCES plano_conta (id),
    CONSTRAINT ck_rateio_cr_valor CHECK (valor > 0)
) ENGINE = InnoDB;

CREATE TABLE recebimento (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    conta_receber_id   BIGINT        NOT NULL,
    forma_pagamento_id BIGINT        NOT NULL,
    data_recebimento   DATE          NOT NULL,
    valor_recebido     DECIMAL(14,2) NOT NULL,
    desconto_aplicado  DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    acrescimo_aplicado DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    observacao         VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT fk_recebimento_conta FOREIGN KEY (conta_receber_id)   REFERENCES conta_receber (id) ON DELETE CASCADE,
    CONSTRAINT fk_recebimento_forma FOREIGN KEY (forma_pagamento_id) REFERENCES forma_pagamento (id),
    CONSTRAINT ck_recebimento_valor CHECK (valor_recebido > 0)
) ENGINE = InnoDB;

CREATE INDEX ix_recebimento_data ON recebimento (data_recebimento);
