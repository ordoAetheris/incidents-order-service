package com.incidents.orderservice.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

/**
 * Request Context Filter — записывает контекст запроса в ThreadLocal для логирования.
 *
 * BUG: ThreadLocal не очищается после запроса.
 * На thread pool (Tomcat) потоки переиспользуются → ThreadLocal Map растёт бесконечно.
 * Каждый запрос ДОБАВЛЯЕТ данные, но никогда не удаляет.
 *
 * Через 8 часов: heap +30MB/час → OOM.
 *
 * Симптом в Grafana:
 * - jvm_memory_used_bytes{area="heap"} растёт линейно
 * - GC не уменьшает baseline (объекты reachable через ThreadLocal → Thread → GC root)
 */
@Component
public class MdcContextFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(MdcContextFilter.class);

    // Симуляция MDC / request context
    // В реальности: SLF4J MDC, Spring RequestContextHolder, или custom ThreadLocal
    private static final ThreadLocal<Map<String, String>> REQUEST_CONTEXT =
            ThreadLocal.withInitial(HashMap::new);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) request;

        // Записываем контекст запроса
        Map<String, String> ctx = REQUEST_CONTEXT.get();
        ctx.put("requestId-" + System.nanoTime(), UUID.randomUUID().toString());
        ctx.put("method-" + System.nanoTime(), httpReq.getMethod());
        ctx.put("uri-" + System.nanoTime(), httpReq.getRequestURI());
        ctx.put("timestamp-" + System.nanoTime(), String.valueOf(System.currentTimeMillis()));
        ctx.put("thread-" + System.nanoTime(), Thread.currentThread().getName());

        // Каждый запрос добавляет 5 entries с УНИКАЛЬНЫМИ ключами (nanoTime)
        // На thread pool: поток обрабатывает 1000 запросов → 5000 entries в Map
        // 200 Tomcat threads × 5000 entries × ~200 bytes = ~200MB leaked

        log.debug("Request context size for thread {}: {}", Thread.currentThread().getName(), ctx.size());

        chain.doFilter(request, response);

        // BUG: нет cleanup!
        // Должно быть: REQUEST_CONTEXT.get().clear(); или REQUEST_CONTEXT.remove();
    }

    /**
     * Для диагностики: вернуть текущий размер контекста.
     */
    public static int getContextSize() {
        return REQUEST_CONTEXT.get().size();
    }
}
