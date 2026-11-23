-- =====================================================================
-- Bancos da versao em microsservicos.
--
-- O MySQL executa os scripts desta pasta UMA UNICA VEZ: na primeira vez
-- que o conteiner sobe com o volume vazio. Ja existindo o volume, nada
-- aqui roda de novo. Para recriar tudo do zero:
--     docker compose down -v && docker compose up -d
--
-- Um banco por microsservico (Aula 10: cambio_service e book_service no
-- mesmo MySQL). Cada servico so conhece o proprio banco; nenhum servico
-- le ou grava tabela de outro. O banco "cpr" continua sendo o do monolito.
--
-- As tabelas NAO sao criadas aqui: cada servico cria as suas com o
-- proprio Flyway ao subir.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS pessoa_service        CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS plano_conta_service   CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS conta_pagar_service   CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS conta_receber_service CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- O usuario cpr (MYSQL_USER) so recebe acesso automatico ao banco cpr.
GRANT ALL PRIVILEGES ON pessoa_service.*        TO 'cpr'@'%';
GRANT ALL PRIVILEGES ON plano_conta_service.*   TO 'cpr'@'%';
GRANT ALL PRIVILEGES ON conta_pagar_service.*   TO 'cpr'@'%';
GRANT ALL PRIVILEGES ON conta_receber_service.* TO 'cpr'@'%';
FLUSH PRIVILEGES;
