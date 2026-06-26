package vn.htmp.moldprofile.api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Correlation + request logging.
 *
 * <p>Đặt requestId (từ header {@code X-Request-Id} do FE gửi, hoặc tự sinh) vào MDC key
 * {@code x-trace-id} — đúng key mà log pattern (framework/.../logging/core/config.xml) đã in sẵn,
 * nên mọi dòng log của 1 request tự mang cùng id để truy vết FE ↔ BE.
 *
 * <p>Chạy với {@code HIGHEST_PRECEDENCE} để id có trong MDC trước cả Spring Security filter.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestTracingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    /** Phải khớp key trong log pattern: %X{x-trace-id}. */
    private static final String MDC_TRACE_ID = "x-trace-id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        MDC.put(MDC_TRACE_ID, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);

        long start = System.currentTimeMillis();
        log.info("→ {} {}", request.getMethod(), request.getRequestURI());
        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = System.currentTimeMillis() - start;
            log.info("← {} {} status={} duration={}ms",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs);
            MDC.remove(MDC_TRACE_ID);
        }
    }

    /** Bỏ qua health/actuator để tránh nhiễu log. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().contains("/actuator");
    }
}
