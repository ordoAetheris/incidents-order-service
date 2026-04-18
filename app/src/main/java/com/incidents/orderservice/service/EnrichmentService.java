package com.incidents.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;

/**
 * Enrichment Service — обогащение данных из внешнего сервиса.
 *
 * BUG: HttpClient без timeout. Если downstream не отвечает — поток висит ВЕЧНО.
 * Tomcat: 200 worker threads. Каждый вызов enrichOrder блокирует один thread.
 * Downstream упал → 200 threads залипают → все endpoints (включая /health) → 503.
 *
 * Симптом в Grafana:
 * - tomcat_threads_busy = 200 (max)
 * - Все endpoints возвращают 503 или timeout
 * - Даже /health не отвечает
 */
@Service
public class EnrichmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrichmentService.class);

    // BUG: HttpClient без connectTimeout и без request timeout
    private final HttpClient httpClient = HttpClient.newHttpClient();

    /**
     * Обогащает заказ данными из внешнего сервиса.
     * BUG: если downstream не отвечает — поток блокируется навсегда.
     */
    public String enrichOrder(Long orderId) {
        try {
            // BUG: нет timeout! Если downstream висит — этот поток висит вечно
            // 10.255.255.1 — non-routable IP, TCP SYN hangs forever (no RST, no timeout)
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://10.255.255.1:9999/api/enrich/" + orderId))
                    // НЕТ .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            log.debug("Enriching order {}", orderId);

            // Этот вызов блокирует поток пока не получит ответ (или навсегда)
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.body();

        } catch (Exception e) {
            // ConnectException если host unreachable — но это может занять минуты (TCP timeout)
            log.warn("Enrichment failed for order {}: {}", orderId, e.getMessage());
            return "enrichment-unavailable";
        }
    }
}
