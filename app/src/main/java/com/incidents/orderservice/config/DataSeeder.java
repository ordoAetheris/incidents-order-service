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

import java.math.BigDecimal;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public DataSeeder(UserRepository userRepository, ProductRepository productRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Data already seeded, skipping");
            return;
        }

        log.info("Seeding 50K users for missing-index incident...");

        productRepository.save(new Product("Laptop Pro", "electronics", new BigDecimal("1299.99"), 50));

        // 50K users — без индекса на email → seq scan = медленный поиск
        for (int i = 1; i <= 50_000; i++) {
            User user = userRepository.save(new User("User-" + i, "user" + i + "@example.com"));
            if (i <= 100) { // orders only for first 100 users
                orderRepository.save(new Order(user, "Product-" + (i % 10), BigDecimal.valueOf(i * 10)));
            }
            if (i % 10_000 == 0) log.info("Seeded {} users...", i);
        }

        log.info("Seeded 50K users. Search by email will be SLOW without index.");
    }
}
