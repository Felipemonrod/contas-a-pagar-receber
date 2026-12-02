ALTER TABLE pessoa
    ADD COLUMN condicao_pagamento VARCHAR(20) NULL COMMENT 'Condicao negociada de pagamento',
    ADD COLUMN desconto_negociado VARCHAR(20) NULL COMMENT 'Desconto acordado com o fornecedor',
    ADD COLUMN prazo_entrega_dias INT          NULL COMMENT 'Prazo de entrega em dias',
    ADD COLUMN vendedor           VARCHAR(50)  NULL COMMENT 'Contato comercial no fornecedor';

ALTER TABLE pessoa
    ADD CONSTRAINT ck_pessoa_prazo_entrega CHECK (prazo_entrega_dias IS NULL OR prazo_entrega_dias >= 0);
