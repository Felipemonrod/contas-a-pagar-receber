# naming-server

Servidor de nomes (Netflix **Eureka**), como o `naming-server` da Aula 11.

| | |
|---|---|
| Porta | 9000 |
| Banco | nenhum |
| Painel | <http://localhost:9000> |

**Função.** Ao subir, cada microsserviço se registra aqui com o seu nome (`spring.application.name`) e passa a enviar sinais de vida. Quem precisa chamar outro serviço — o `api-gateway` e os serviços que usam Feign — pergunta ao Eureka onde estão as instâncias daquele nome. Assim nenhum serviço guarda a porta de outro, e uma segunda instância entra no balanceamento sem mudar configuração.

Responde à pergunta do enunciado "como um serviço identifica outro?".

**Configuração.** O próprio servidor não se registra nem busca o registro (`eureka.client.register-with-eureka=false`, `fetch-registry=false`).

**Ordem de subida.** Deve ser o **primeiro** a subir.

```sh
mvnw.cmd spring-boot:run
```
