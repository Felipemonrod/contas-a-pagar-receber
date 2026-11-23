-- Dados de dominio para os testes do conta-pagar-service.
--
-- No ambiente real estes registros vem da migration V2 do Flyway. Como os
-- testes rodam em H2 com o schema gerado pelo Hibernate, o Flyway fica
-- desligado e a carga precisa ser feita aqui.
--
-- Pessoa e plano de contas NAO ficam neste banco: moram no pessoa-service
-- e no plano-conta-service, e nos testes sao simulados com @MockitoBean.
--
-- Mantenha em sincronia com V2__dados_dominio.sql.

INSERT INTO situacao_conta (codigo, descricao) VALUES
    ('ABERTA',    'Titulo lancado e ainda nao quitado'),
    ('PARCIAL',   'Titulo com quitacao parcial'),
    ('PAGA',      'Titulo a pagar integralmente quitado'),
    ('RECEBIDA',  'Titulo a receber integralmente quitado'),
    ('VENCIDA',   'Titulo em aberto apos a data de vencimento'),
    ('CANCELADA', 'Titulo cancelado, mantido para consulta');

INSERT INTO tipo_titulo (codigo, descricao) VALUES
    ('DUPLICATA',        'Duplicata'),
    ('NOTA_PROMISSORIA', 'Nota Promissoria'),
    ('OUTROS',           'Outros');

INSERT INTO forma_pagamento (codigo, descricao) VALUES
    ('DINHEIRO',      'Dinheiro'),
    ('PIX',           'PIX'),
    ('BOLETO',        'Boleto bancario'),
    ('TRANSFERENCIA', 'Transferencia bancaria'),
    ('CHEQUE',        'Cheque'),
    ('CARTAO',        'Cartao');
