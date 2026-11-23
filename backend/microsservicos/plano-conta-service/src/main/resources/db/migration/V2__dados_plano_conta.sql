-- =====================================================================
-- plano-conta-service - carga inicial do plano de contas.
--
-- INSERTs copiados do V2 do monolito, identicos.
-- =====================================================================

-- Plano de contas inicial, seguindo a estrutura hierarquica do livro
-- (cap. 3, p. 49-50): contas consolidadas agrupam e nao recebem lancamento.
INSERT INTO plano_conta (codigo, descricao, superior_id, consolidada) VALUES
    ('1',      'ATIVO',                  NULL, TRUE),
    ('2',      'PASSIVO',                NULL, TRUE);

INSERT INTO plano_conta (codigo, descricao, superior_id, consolidada) VALUES
    ('11',     'ATIVO CIRCULANTE',       (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '1') AS t), TRUE),
    ('21',     'PASSIVO CIRCULANTE',     (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '2') AS t), TRUE);

INSERT INTO plano_conta (codigo, descricao, superior_id, consolidada) VALUES
    ('11.01',  'Caixa',                  (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '11') AS t), FALSE),
    ('11.02',  'Bancos c/ Movimento',    (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '11') AS t), FALSE),
    ('11.03',  'Clientes a Receber',     (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '11') AS t), FALSE),
    ('21.01',  'Fornecedores',           (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '21') AS t), FALSE),
    ('21.02',  'Duplicatas a Pagar',     (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '21') AS t), FALSE),
    ('21.03',  'Energia Eletrica',       (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '21') AS t), FALSE),
    ('21.04',  'Agua',                   (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '21') AS t), FALSE),
    ('21.05',  'Telefone',               (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '21') AS t), FALSE),
    ('21.06',  'Condominio',             (SELECT id FROM (SELECT id FROM plano_conta WHERE codigo = '21') AS t), FALSE);
