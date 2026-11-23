package com.ifgoianomih.conta_receber_service.proxy;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import com.ifgoianomih.conta_receber_service.shared.CorrelationIdFilter;

import feign.RequestInterceptor;
import feign.RequestTemplate;

/**
 * Repassa o X-Correlation-Id em toda chamada Feign que este servico fizer.
 *
 * Sem isto, o id criado pelo gateway pararia aqui, e o log do
 * pessoa-service mostraria um id diferente para a mesma requisicao.
 */
@Component
public class CorrelationIdFeignInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        String id = MDC.get(CorrelationIdFilter.CHAVE_LOG);
        if (id != null) {
            template.header(CorrelationIdFilter.CABECALHO, id);
        }
    }
}
