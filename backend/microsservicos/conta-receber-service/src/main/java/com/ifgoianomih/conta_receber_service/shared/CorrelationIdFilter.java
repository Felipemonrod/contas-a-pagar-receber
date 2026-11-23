package com.ifgoianomih.conta_receber_service.shared;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Le o X-Correlation-Id criado pelo api-gateway e o coloca no MDC do log.
 *
 * O MDC e um "bloco de notas" do slf4j ligado a thread da requisicao: tudo
 * o que for logado durante esta requisicao sai com o id entre colchetes
 * (ver logging.pattern.level no application.properties). Assim da para
 * encontrar, nos logs de todos os servicos, as linhas de uma mesma
 * requisicao.
 *
 * Se a chamada veio direto ao servico (sem passar pelo gateway), um id novo
 * e gerado aqui.
 */
@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CABECALHO = "X-Correlation-Id";
    public static final String CHAVE_LOG = "correlationId";

    private static final Logger logger = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String recebido = request.getHeader(CABECALHO);
        String id = (recebido == null || recebido.isBlank()) ? UUID.randomUUID().toString() : recebido;

        MDC.put(CHAVE_LOG, id);
        // O gateway ja devolve o id na resposta; aqui so registramos a
        // chegada, para o id aparecer no log de todos os servicos.
        logger.info("Requisicao recebida: {} {}", request.getMethod(), request.getRequestURI());
        try {
            chain.doFilter(request, response);
        } finally {
            // A thread volta para o pool do Tomcat; o id nao pode vazar
            // para a proxima requisicao que ela atender.
            MDC.remove(CHAVE_LOG);
        }
    }
}
