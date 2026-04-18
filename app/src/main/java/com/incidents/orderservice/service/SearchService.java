package com.incidents.orderservice.service;

import com.incidents.orderservice.entity.Order;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * Search Service — поиск заказов по email клиента.
 *
 * BUG: SQL query фильтрует по users.email через JOIN, но индекса на email нет.
 * С 5 users — быстро (seq scan на 5 rows). С 100K users — 5+ секунд (seq scan на 100K rows).
 *
 * Симптом в Grafana:
 * - /api/orders/search?email=... → p99 растёт с количеством данных
 * - С 5 users: 5ms. С 100K users: 5000ms.
 *
 * EXPLAIN ANALYZE покажет: Seq Scan on users (без Index Scan)
 */
@Service
public class SearchService {

    private final DataSource dataSource;

    public SearchService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Поиск заказов по email пользователя.
     * BUG: нет индекса на users.email → full table scan при каждом запросе.
     */
    public List<Map<String, Object>> searchByEmail(String email) {
        String sql = """
                SELECT o.id, o.product, o.amount, o.status, u.name, u.email
                FROM orders o
                JOIN users u ON o.user_id = u.id
                WHERE u.email = ?
                """;

        List<Map<String, Object>> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                results.add(Map.of(
                        "orderId", rs.getLong("id"),
                        "product", rs.getString("product"),
                        "amount", rs.getBigDecimal("amount"),
                        "status", rs.getString("status"),
                        "userName", rs.getString("name"),
                        "userEmail", rs.getString("email")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Search failed", e);
        }
        return results;
    }
}
