-- Papeis fixos do sistema (copiado do V2 do monolito). As regras de negocio
-- dos outros servicos referenciam estes codigos: CLIENTE e FORNECEDOR.

INSERT INTO papel (codigo, descricao) VALUES
    ('CLIENTE',    'Cliente - origem de contas a receber'),
    ('FORNECEDOR', 'Fornecedor - origem de contas a pagar');
