package com.ifgoianomih.conta_receber_service.proxy;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import com.ifgoianomih.conta_receber_service.shared.CorrelationIdFilter;

import feign.RequestInterceptor;
import feign.RequestTemplate;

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
