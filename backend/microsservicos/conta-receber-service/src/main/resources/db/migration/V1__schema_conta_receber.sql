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

CREATE TABLE conta_receber (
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
    CONSTRAINT uk_conta_receber_titulo UNIQUE (numero_titulo),
    CONSTRAINT fk_conta_receber_tipo     FOREIGN KEY (tipo_titulo_id) REFERENCES tipo_titulo (id),
    CONSTRAINT fk_conta_receber_situacao FOREIGN KEY (situacao_id)    REFERENCES situacao_conta (id),
    CONSTRAINT ck_conta_receber_valor    CHECK (valor > 0),
    CONSTRAINT ck_conta_receber_datas    CHECK (vencimento >= emissao)
) ENGINE = InnoDB;

CREATE INDEX ix_conta_receber_venc   ON conta_receber (vencimento, situacao_id);
CREATE INDEX ix_conta_receber_pessoa ON conta_receber (pessoa_id);

-- Rateio do titulo entre categorias (N:N com atributo, 2FN).
CREATE TABLE rateio_conta_receber (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    conta_receber_id BIGINT        NOT NULL,
    plano_conta_id   BIGINT        NOT NULL,    -- id no plano-conta-service (sem FK)
    categoria        VARCHAR(90)   NOT NULL,    -- copia: "11.03 - Clientes a Receber"
    valor            DECIMAL(14,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_rateio_cr UNIQUE (conta_receber_id, plano_conta_id),
    CONSTRAINT fk_rateio_cr_conta FOREIGN KEY (conta_receber_id) REFERENCES conta_receber (id) ON DELETE CASCADE,
    CONSTRAINT ck_rateio_cr_valor CHECK (valor > 0)
) ENGINE = InnoDB;

-- Um titulo pode ser quitado em mais de um recebimento (parcial).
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

CREATE TABLE banco (
    id     BIGINT      NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(4)  NOT NULL,
    nome   VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_banco_codigo UNIQUE (codigo)
) ENGINE = InnoDB;

CREATE TABLE agencia (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    banco_id  BIGINT      NOT NULL,
    numero    VARCHAR(10) NOT NULL,
    nome      VARCHAR(60) NOT NULL,
    endereco  VARCHAR(120),
    gerente   VARCHAR(60),
    telefone  VARCHAR(20),
    ramal     VARCHAR(6),
    fax       VARCHAR(20),
    email     VARCHAR(80),
    criado_em DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_agencia_banco_numero UNIQUE (banco_id, numero),
    CONSTRAINT fk_agencia_banco FOREIGN KEY (banco_id) REFERENCES banco (id)
) ENGINE = InnoDB;

CREATE TABLE conta_corrente (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    agencia_id BIGINT        NOT NULL,
    numero     VARCHAR(15)   NOT NULL,
    tipo       VARCHAR(20)   NOT NULL DEFAULT 'CORRENTE',
    limite     DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ativa      BOOLEAN       NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_conta_corrente_agencia_numero UNIQUE (agencia_id, numero),
    CONSTRAINT fk_conta_corrente_agencia FOREIGN KEY (agencia_id) REFERENCES agencia (id),
    CONSTRAINT ck_conta_corrente_limite CHECK (limite >= 0)
) ENGINE = InnoDB;

CREATE INDEX ix_agencia_banco ON agencia (banco_id);
CREATE INDEX ix_conta_corrente_agencia ON conta_corrente (agencia_id);

CREATE TABLE cartorio (
    id       BIGINT      NOT NULL AUTO_INCREMENT,
    nome     VARCHAR(60) NOT NULL,
    contato  VARCHAR(60),
    telefone VARCHAR(20),
    PRIMARY KEY (id),
    CONSTRAINT uk_cartorio_nome UNIQUE (nome)
) ENGINE = InnoDB;

CREATE TABLE remessa_cartorio (
    id               BIGINT   NOT NULL AUTO_INCREMENT,
    cartorio_id      BIGINT   NOT NULL,
    conta_receber_id BIGINT   NOT NULL,
    data_remessa     DATE     NOT NULL,
    data_protesto    DATE,
    data_baixa       DATE,
    observacao       VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT fk_remessa_cartorio   FOREIGN KEY (cartorio_id)      REFERENCES cartorio (id),
    CONSTRAINT fk_remessa_titulo     FOREIGN KEY (conta_receber_id) REFERENCES conta_receber (id),
    -- Um titulo so pode estar em uma remessa ativa por vez
    CONSTRAINT uk_remessa_titulo     UNIQUE (conta_receber_id),
    CONSTRAINT ck_remessa_protesto   CHECK (data_protesto IS NULL OR data_protesto >= data_remessa),
    CONSTRAINT ck_remessa_baixa      CHECK (data_baixa    IS NULL OR data_baixa    >= data_remessa)
) ENGINE = InnoDB;

CREATE INDEX ix_remessa_cartorio ON remessa_cartorio (cartorio_id);
CREATE INDEX ix_remessa_data     ON remessa_cartorio (data_remessa);

CREATE TABLE cheque_pre_datado (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    numero_cheque     VARCHAR(10)   NOT NULL,
    pessoa_id         BIGINT        NOT NULL,   -- id no pessoa-service (sem FK)
    pessoa_nome       VARCHAR(100)  NOT NULL,   -- copia do nome do emitente
    conta_corrente_id BIGINT        NOT NULL,
    emissao           DATE          NOT NULL,
    deposito          DATE          NOT NULL,
    valor             DECIMAL(14,2) NOT NULL,
    situacao          VARCHAR(20)   NOT NULL DEFAULT 'EM_CARTEIRA',
    conta_receber_id  BIGINT        NULL,
    descricao         VARCHAR(80),
    criado_em         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_cheque_conta_numero UNIQUE (conta_corrente_id, numero_cheque),
    CONSTRAINT fk_cheque_conta   FOREIGN KEY (conta_corrente_id) REFERENCES conta_corrente (id),
    CONSTRAINT fk_cheque_titulo  FOREIGN KEY (conta_receber_id)  REFERENCES conta_receber (id),
    CONSTRAINT ck_cheque_valor   CHECK (valor > 0),
    CONSTRAINT ck_cheque_datas   CHECK (deposito >= emissao)
) ENGINE = InnoDB;

CREATE INDEX ix_cheque_deposito ON cheque_pre_datado (deposito, situacao);
CREATE INDEX ix_cheque_pessoa   ON cheque_pre_datado (pessoa_id);
