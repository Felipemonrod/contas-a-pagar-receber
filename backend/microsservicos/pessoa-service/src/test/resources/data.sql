-- Dados de dominio para os testes do pessoa-service.
--
-- No ambiente real estes registros vem da migration V2 do Flyway. Como os
-- testes rodam em H2 com o schema gerado pelo Hibernate, o Flyway fica
-- desligado e a carga precisa ser feita aqui.
--
-- Mantenha em sincronia com V2__dados_papel.sql.

INSERT INTO papel (codigo, descricao) VALUES
    ('CLIENTE',    'Cliente - origem de contas a receber'),
    ('FORNECEDOR', 'Fornecedor - origem de contas a pagar');
