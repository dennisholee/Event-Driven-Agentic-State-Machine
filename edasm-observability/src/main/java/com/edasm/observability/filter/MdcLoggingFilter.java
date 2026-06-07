package com.edasm.observability.filter;

import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@Order(0)
@ConditionalOnProperty(value = "edasm.observability.mdc-filter-enabled", havingValue = "true", matchIfMissing = true)
public class MdcLoggingFilter implements WebFilter {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String SESSION_ID_HEADER = "X-Session-Id";
    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        final String traceId = request.getHeaders().getFirst(TRACE_ID_HEADER) != null
                && !request.getHeaders().getFirst(TRACE_ID_HEADER).isBlank()
                ? request.getHeaders().getFirst(TRACE_ID_HEADER)
                : UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        final String sessionId = request.getHeaders().getFirst(SESSION_ID_HEADER);
        final String correlationId = request.getHeaders().getFirst(CORRELATION_ID_HEADER);

        return chain.filter(exchange)
                .contextWrite(ctx -> {
                    MDC.put("traceId", traceId);
                    if (sessionId != null) MDC.put("sessionId", sessionId);
                    if (correlationId != null) MDC.put("correlationId", correlationId);
                    return ctx;
                })
                .doFinally(signalType -> MDC.clear());
    }
}