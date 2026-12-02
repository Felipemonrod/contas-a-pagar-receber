CREATE TABLE despesa (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    plano_conta_id      BIGINT        NOT NULL,
    descricao           VARCHAR(80)   NOT NULL,
    valor_previsto      DECIMAL(14,2) NOT NULL,
    data_lancamento     DATE          NOT NULL,
    previsao_pagamento  DATE          NOT NULL,
    conta_pagar_id      BIGINT,                    -- preenchida quando vira titulo
    PRIMARY KEY (id),
    CONSTRAINT fk_despesa_plano  FOREIGN KEY (plano_conta_id) REFERENCES plano_conta (id),
    CONSTRAINT fk_despesa_titulo FOREIGN KEY (conta_pagar_id) REFERENCES conta_pagar (id),
    CONSTRAINT uk_despesa_titulo UNIQUE (conta_pagar_id),   -- um titulo por despesa
    CONSTRAINT ck_despesa_valor  CHECK (valor_previsto > 0)
) ENGINE = InnoDB;

CREATE INDEX ix_despesa_previsao ON despesa (previsao_pagamento);
