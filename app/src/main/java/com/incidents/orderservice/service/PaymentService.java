package com.incidents.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Payment Service — обработка платежей с raw JDBC.
 *
 * BUG: Connection leak в error path.
 * При SQLException connection не возвращается в пул (нет finally/try-with-resources).
 * При 5% error rate: каждые ~20 ошибок = 1 leaked connection.
 * HikariCP maxPoolSize=20 → через ~400 ошибочных запросов = pool exhausted → все endpoints таймаутят.
 *
 * Симптом в Grafana: hikaricp_connections_active растёт монотонно, idle падает до 0.
 * Симптом в логах: "Connection is not available, request timed out after 5000ms"
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final DataSource dataSource;

    public PaymentService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Обработка платежа — raw JDBC для "оптимизации".
     *
     * BUG: connection.close() не вызывается при SQLException.
     * Правильный код: try-with-resources.
     */
    public boolean processPayment(Long orderId, double amount) {
        Connection connection = null;
        try {
            connection = dataSource.getConnection();

            // Проверить заказ существует
            PreparedStatement checkStmt = connection.prepareStatement(
                    "SELECT id, status FROM orders WHERE id = ?");
            checkStmt.setLong(1, orderId);
            ResultSet rs = checkStmt.executeQuery();

            if (!rs.next()) {
                // BUG: connection не закрыт при early return!
                log.warn("Order {} not found", orderId);
                return false;
            }

            String status = rs.getString("status");
            if (!"CREATED".equals(status)) {
                // BUG: ещё один early return без close
                log.warn("Order {} already in status {}", orderId, status);
                return false;
            }

            // Обновить статус
            PreparedStatement updateStmt = connection.prepareStatement(
                    "UPDATE orders SET status = 'PAID' WHERE id = ?");
            updateStmt.setLong(1, orderId);
            updateStmt.executeUpdate();

            connection.close(); // закрываем только в happy path!
            log.info("Payment processed for order {}", orderId);
            return true;

        } catch (SQLException e) {
            // BUG: connection НЕ закрыт в catch!
            // connection leak → pool exhaustion
            log.error("Payment failed for order {}: {}", orderId, e.getMessage());
            return false;
        }
        // Нет finally { if (connection != null) connection.close(); }
    }
}
