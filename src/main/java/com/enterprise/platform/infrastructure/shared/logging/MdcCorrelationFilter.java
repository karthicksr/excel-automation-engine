package com.enterprise.platform.infrastructure.shared.logging;

import com.enterprise.platform.core.domain.model.CorrelationContext;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.UUID;

/**
 * Cross-cutting infrastructure filter mapping transaction tracking tokens onto ThreadLocal logging contexts.
 * Guarantees that every log line contains standard transaction metadata without manual method injection.
 */
@Component
public class MdcCorrelationFilter implements Filter {

    private static final String CORRELATION_HEADER = "X-Correlation-ID";
    private static final String REQUEST_HEADER = "X-Request-ID";
    
    private static final String MDC_CORRELATION_KEY = "correlation_id";
    private static final String MDC_REQUEST_KEY = "request_id";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // No custom filter initialization required
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        if (request instanceof HttpServletRequest httpRequest) {
            // Extract existing parameters from headers or generate new fallback tracking coordinates
            String correlationId = httpRequest.getHeader(CORRELATION_HEADER);
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }

            String requestId = httpRequest.getHeader(REQUEST_HEADER);
            if (requestId == null || requestId.isBlank()) {
                requestId = UUID.randomUUID().toString();
            }

            // Sync values to the core domain context wrapper
            CorrelationContext.setContext(correlationId, requestId);

            // Populate the SLF4J MDC map for structured logging outputs[cite: 1, 3]
            MDC.put(MDC_CORRELATION_KEY, correlationId);
            MDC.put(MDC_REQUEST_KEY, requestId);

            if (response instanceof HttpServletResponse httpResponse) {
                httpResponse.setHeader(CORRELATION_HEADER, correlationId);
                httpResponse.setHeader(REQUEST_HEADER, requestId);
            }
        }

        try {
            chain.doFilter(request, response);
        } finally {
            // Avoid context leaks within the thread pool by aggressively cleaning up context states
            MDC.remove(MDC_CORRELATION_KEY);
            MDC.remove(MDC_REQUEST_KEY);
            CorrelationContext.clearContext();
        }
    }

    @Override
    public void destroy() {
        // No custom filter teardown operations required
    }
}