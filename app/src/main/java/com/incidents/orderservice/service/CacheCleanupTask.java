package com.incidents.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache Cleanup Task — периодическая очистка кеша.
 *
 * BUG: Вызывает System.gc() после очистки "для надёжности".
 * System.gc() → Full GC → STW пауза 2-5 секунд.
 * Каждые 30 секунд (ускорено для демо, в проде: каждые 5 минут).
 *
 * Симптом в Grafana:
 * - GC pause spike каждые 30 секунд
 * - p99 spike совпадает с GC (STW останавливает ВСЕ потоки)
 * - jvm_gc_pause_seconds_max внезапно 2-5 секунд
 */
@Component
public class CacheCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(CacheCleanupTask.class);

    // Локальный кеш (вместо Redis, для "оптимизации")
    private final Map<String, CacheEntry> localCache = new ConcurrentHashMap<>();

    record CacheEntry(String value, long createdAt) {}

    public void put(String key, String value) {
        localCache.put(key, new CacheEntry(value, System.currentTimeMillis()));
    }

    public String get(String key) {
        CacheEntry entry = localCache.get(key);
        return entry != null ? entry.value() : null;
    }

    /**
     * Периодическая очистка старых записей.
     * BUG: System.gc() в конце — Full GC каждые 30 секунд!
     */
    @Scheduled(fixedRate = 30_000)
    public void cleanupExpiredEntries() {
        long now = System.currentTimeMillis();
        long ttlMs = 60_000; // 1 minute TTL

        int before = localCache.size();
        localCache.entrySet().removeIf(e -> now - e.getValue().createdAt() > ttlMs);
        int removed = before - localCache.size();

        log.info("Cache cleanup: removed {} entries, {} remaining", removed, localCache.size());

        // BUG: "для надёжности" вызываем GC после очистки
        // System.gc() → Full GC → STW 2-5 секунд → все HTTP requests зависают
        System.gc();

        log.info("Cache cleanup done, GC triggered");
    }

    public int getCacheSize() {
        return localCache.size();
    }
}
