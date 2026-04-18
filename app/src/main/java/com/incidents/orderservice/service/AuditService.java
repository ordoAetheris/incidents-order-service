package com.incidents.orderservice.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Audit Service — записывает аудит-лог через raw EntityManager.
 *
 * BUG: EntityManager/Transaction не закрывается при ошибке.
 * Каждый незакрытый EntityManager удерживает DB connection.
 * При 5% error rate → connection leak → pool exhaustion.
 *
 * Симптом в Grafana:
 * - hikaricp_connections_active растёт, idle → 0
 * - Через 10-20 минут: все запросы timeout
 * - DB сторона: idle connections в pg_stat_activity
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final EntityManagerFactory emf;

    public AuditService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /**
     * Записать аудит-событие.
     * BUG: при исключении EntityManager не закрывается → connection leak.
     */
    public void logAudit(String action, String details) {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        tx.begin();

        try {
            em.createNativeQuery(
                    "INSERT INTO audit_log (action, details, created_at) VALUES (?, ?, NOW())")
                    .setParameter(1, action)
                    .setParameter(2, details)
                    .executeUpdate();

            // Симуляция: 10% запросов бросают ошибку
            if (details.hashCode() % 10 == 0) {
                throw new RuntimeException("Simulated audit error");
            }

            tx.commit();
            em.close(); // закрываем только в happy path!

        } catch (Exception e) {
            // BUG: нет tx.rollback() и нет em.close() в catch!
            // EntityManager держит connection → connection leak
            log.warn("Audit failed: {}", e.getMessage());
            // Должно быть:
            // if (tx.isActive()) tx.rollback();
            // em.close();
        }
    }
}
