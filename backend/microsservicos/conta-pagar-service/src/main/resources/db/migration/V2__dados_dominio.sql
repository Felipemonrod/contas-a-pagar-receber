-- Dados de dominio (copia do V2 do monolito, mesmos codigos).
-- As regras de negocio referenciam estes codigos diretamente.

INSERT INTO situacao_conta (codigo, descricao) VALUES
    ('ABERTA',    'Titulo lancado e ainda nao quitado'),
    ('PARCIAL',   'Titulo com quitacao parcial'),
    ('PAGA',      'Titulo a pagar integralmente quitado'),
    ('RECEBIDA',  'Titulo a receber integralmente quitado'),
    ('VENCIDA',   'Titulo em aberto apos a data de vencimento'),
    ('CANCELADA', 'Titulo cancelado, mantido para consulta');

-- Tipos conforme o formulario de lancamento do livro (cap. 3, p. 60).
INSERT INTO tipo_titulo (codigo, descricao) VALUES
    ('DUPLICATA',         'Duplicata'),
    ('NOTA_PROMISSORIA',  'Nota Promissoria'),
    ('OUTROS',            'Outros');

INSERT INTO forma_pagamento (codigo, descricao) VALUES
    ('DINHEIRO',      'Dinheiro'),
    ('PIX',           'PIX'),
    ('BOLETO',        'Boleto bancario'),
    ('TRANSFERENCIA', 'Transferencia bancaria'),
    ('CHEQUE',        'Cheque'),
    ('CARTAO',        'Cartao');
