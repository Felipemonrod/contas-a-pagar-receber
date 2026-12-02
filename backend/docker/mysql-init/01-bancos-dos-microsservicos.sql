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
