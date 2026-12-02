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

CREATE TABLE lancamento (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    conta_credito_id  BIGINT        NOT NULL,
    conta_debito_id   BIGINT        NOT NULL,
    valor             DECIMAL(14,2) NOT NULL,
    descricao         VARCHAR(80)   NOT NULL,
    data              DATE          NOT NULL,
    status            VARCHAR(20)   NOT NULL DEFAULT 'ATIVO',
    criado_em         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_lancamento_credito FOREIGN KEY (conta_credito_id) REFERENCES plano_conta (id),
    CONSTRAINT fk_lancamento_debito  FOREIGN KEY (conta_debito_id)  REFERENCES plano_conta (id),
    CONSTRAINT ck_lancamento_valor   CHECK (valor > 0),
    -- Partida dobrada: credito e debito precisam ser contas diferentes
    CONSTRAINT ck_lancamento_contas  CHECK (conta_credito_id <> conta_debito_id)
) ENGINE = InnoDB;

CREATE INDEX ix_lancamento_data ON lancamento (data);
