package com.incidents.orderservice.config;

import com.incidents.orderservice.entity.Order;
import com.incidents.orderservice.entity.Product;
import com.incidents.orderservice.entity.User;
import com.incidents.orderservice.repository.OrderRepository;
import com.incidents.orderservice.repository.ProductRepository;
import com.incidents.orderservice.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final DataSource dataSource;

    public DataSeeder(UserRepository userRepository, ProductRepository productRepository, OrderRepository orderRepository, DataSource dataSource) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Data already seeded, skipping");
            return;
        }

        log.info("Seeding initial data...");

        // Create audit_log table for AuditService
        try (Connection conn = dataSource.getConnection()) {
            conn.createStatement().execute(
                "CREATE TABLE IF NOT EXISTS audit_log (id BIGSERIAL PRIMARY KEY, action VARCHAR(255), details TEXT, created_at TIMESTAMP DEFAULT NOW())");
            log.info("Created audit_log table");
        } catch (Exception e) {
            log.warn("Could not create audit_log: {}", e.getMessage());
        }

        User alice = userRepository.save(new User("Alice Johnson", "alice@example.com"));
        User bob = userRepository.save(new User("Bob Smith", "bob@example.com"));
        User charlie = userRepository.save(new User("Charlie Brown", "charlie@example.com"));
        User diana = userRepository.save(new User("Diana Prince", "diana@example.com"));
        User eve = userRepository.save(new User("Eve Wilson", "eve@example.com"));

        productRepository.save(new Product("Laptop Pro", "electronics", new BigDecimal("1299.99"), 50));
        productRepository.save(new Product("Wireless Mouse", "electronics", new BigDecimal("29.99"), 200));
        productRepository.save(new Product("Java Book", "books", new BigDecimal("49.99"), 100));
        productRepository.save(new Product("Standing Desk", "furniture", new BigDecimal("599.99"), 30));
        productRepository.save(new Product("Monitor 27\"", "electronics", new BigDecimal("399.99"), 75));

        orderRepository.save(new Order(alice, "Laptop Pro", new BigDecimal("1299.99")));
        orderRepository.save(new Order(alice, "Wireless Mouse", new BigDecimal("29.99")));
        orderRepository.save(new Order(bob, "Java Book", new BigDecimal("49.99")));
        orderRepository.save(new Order(charlie, "Standing Desk", new BigDecimal("599.99")));
        orderRepository.save(new Order(diana, "Monitor 27\"", new BigDecimal("399.99")));

        log.info("Seeded 5 users, 5 products, 5 orders");
    }
}
