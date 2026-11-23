-- =====================================================================
-- plano-conta-service - schema inicial.
--
-- Este banco (plano_conta_service) pertence SO a este servico. Guarda o
-- plano de contas (arvore de categorias) e os lancamentos contabeis por
-- partida dobrada. Os outros servicos guardam apenas o id da categoria
-- (e uma copia do rotulo) e perguntam por ela via REST.
--
-- Tabelas copiadas do V1 (plano_conta) e do V7 (lancamento) do monolito
-- (backend/monolito), sem alterar nenhum nome de coluna. As FKs do
-- lancamento para plano_conta continuam, pois estao no mesmo banco.
-- Os ALTER TABLE do V7 sobre despesa, conta_pagar e conta_receber NAO
-- entram aqui: essas tabelas pertencem a outros servicos.
-- =====================================================================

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

-- =====================================================================
-- Lancamento contabil (livro, cap. 12; estrutura no cap. 5, p. 75)
--
-- RN14: todo lancamento tem uma conta de credito e uma de debito, valor,
-- data e status - partida dobrada, refletindo ativo e passivo.
-- =====================================================================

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
