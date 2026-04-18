package com.incidents.orderservice.service;

import com.incidents.orderservice.entity.Product;
import com.incidents.orderservice.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

/**
 * Product Service с кешированием в Redis.
 *
 * BUG: Cache stampede (thundering herd).
 * При expire кеша ВСЕ потоки одновременно идут в DB.
 * TTL = 30 сек (ускорено для демо).
 * Под нагрузкой 50 RPS: каждые 30 сек — 50 одновременных DB queries.
 *
 * Симптом в Grafana: p99 spike каждые 30 сек.
 * Симптом в HikariCP: active connections spike.
 * Симптом в PostgreSQL: CPU spike.
 */
@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);
    private static final String CACHE_KEY = "products:featured";
    private static final Duration CACHE_TTL = Duration.ofSeconds(30);

    private final ProductRepository productRepository;
    private final CacheService cacheService;

    public ProductService(ProductRepository productRepository, CacheService cacheService) {
        this.productRepository = productRepository;
        this.cacheService = cacheService;
    }

    /**
     * Получить featured products (с кешированием).
     *
     * BUG: При cache miss ВСЕ потоки одновременно идут в DB.
     * Нет locking / single-flight: 50 параллельных тяжёлых запросов.
     */
    public List<Product> getFeaturedProducts() {
        String cached = cacheService.get(CACHE_KEY);
        if (cached != null) {
            log.debug("Cache HIT for featured products");
            return productRepository.findAll(); // simplified: return from DB, real would deserialize
        }

        log.warn("Cache MISS for featured products — loading from DB");

        // BUG: Нет защиты от thundering herd!
        // Все потоки попадают сюда одновременно при expire
        List<Product> products = loadFeaturedProductsSlowly();

        cacheService.put(CACHE_KEY, "loaded:" + products.size(), CACHE_TTL);
        return products;
    }

    /**
     * Тяжёлый запрос к БД (симуляция: 500ms).
     * В реальности: complex JOIN + aggregation.
     */
    private List<Product> loadFeaturedProductsSlowly() {
        try {
            Thread.sleep(500); // симуляция тяжёлого query
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return productRepository.findAll();
    }
}
