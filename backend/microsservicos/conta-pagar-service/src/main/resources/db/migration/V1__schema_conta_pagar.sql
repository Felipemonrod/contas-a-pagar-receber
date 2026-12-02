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

CREATE TABLE conta_pagar (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    numero_titulo     VARCHAR(20)   NOT NULL,
    pessoa_id         BIGINT        NOT NULL,   -- id no pessoa-service (sem FK)
    pessoa_nome       VARCHAR(100)  NOT NULL,   -- copia feita no lancamento
    pessoa_documento  VARCHAR(18)   NOT NULL,   -- copia do CPF/CNPJ (o "CGC" do livro)
    tipo_titulo_id    BIGINT        NOT NULL,
    situacao_id       BIGINT        NOT NULL,
    valor             DECIMAL(14,2) NOT NULL,
    emissao           DATE          NOT NULL,
    vencimento        DATE          NOT NULL,
    desconto          DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    validade_desconto DATE,
    acrescimo_dia     DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    observacao        VARCHAR(255),
    lancamento_id     BIGINT        NULL,       -- id no plano-conta-service (sem FK)
    criado_em         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    -- Impede o mesmo titulo duas vezes, mesmo que a requisicao chegue repetida.
    CONSTRAINT uk_conta_pagar_titulo UNIQUE (numero_titulo),
    CONSTRAINT fk_conta_pagar_tipo     FOREIGN KEY (tipo_titulo_id) REFERENCES tipo_titulo (id),
    CONSTRAINT fk_conta_pagar_situacao FOREIGN KEY (situacao_id)    REFERENCES situacao_conta (id),
    CONSTRAINT ck_conta_pagar_valor    CHECK (valor > 0),
    CONSTRAINT ck_conta_pagar_datas    CHECK (vencimento >= emissao)
) ENGINE = InnoDB;

CREATE INDEX ix_conta_pagar_venc    ON conta_pagar (vencimento, situacao_id);
CREATE INDEX ix_conta_pagar_pessoa  ON conta_pagar (pessoa_id);

-- Rateio do titulo entre categorias (N:N com atributo, 2FN).
CREATE TABLE rateio_conta_pagar (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    conta_pagar_id BIGINT        NOT NULL,
    plano_conta_id BIGINT        NOT NULL,      -- id no plano-conta-service (sem FK)
    categoria      VARCHAR(90)   NOT NULL,      -- copia: "21.03 - Energia Eletrica"
    valor          DECIMAL(14,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_rateio_cp UNIQUE (conta_pagar_id, plano_conta_id),
    CONSTRAINT fk_rateio_cp_conta FOREIGN KEY (conta_pagar_id) REFERENCES conta_pagar (id) ON DELETE CASCADE,
    CONSTRAINT ck_rateio_cp_valor CHECK (valor > 0)
) ENGINE = InnoDB;

-- Um titulo pode ser quitado em mais de um pagamento (parcial).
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

CREATE TABLE despesa (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    plano_conta_id      BIGINT        NOT NULL,   -- id no plano-conta-service (sem FK)
    categoria           VARCHAR(90)   NOT NULL,   -- copia do rotulo da categoria
    descricao           VARCHAR(80)   NOT NULL,
    valor_previsto      DECIMAL(14,2) NOT NULL,
    data_lancamento     DATE          NOT NULL,
    previsao_pagamento  DATE          NOT NULL,
    conta_pagar_id      BIGINT,                   -- preenchida quando vira titulo
    lancamento_id       BIGINT        NULL,       -- id no plano-conta-service (sem FK)
    PRIMARY KEY (id),
    -- Aqui a FK continua: despesa e titulo estao no MESMO banco.
    CONSTRAINT fk_despesa_titulo FOREIGN KEY (conta_pagar_id) REFERENCES conta_pagar (id),
    CONSTRAINT uk_despesa_titulo UNIQUE (conta_pagar_id),   -- um titulo por despesa
    CONSTRAINT ck_despesa_valor  CHECK (valor_previsto > 0)
) ENGINE = InnoDB;

CREATE INDEX ix_despesa_previsao ON despesa (previsao_pagamento);
