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

        log.info("Seeding data for N+1 incident (500 users, 5000 orders)...");

        String[] products = {"Laptop", "Phone", "Tablet", "Monitor", "Keyboard",
                "Mouse", "Headphones", "Camera", "Speaker", "Watch"};

        productRepository.save(new Product("Laptop Pro", "electronics", new BigDecimal("1299.99"), 50));
        productRepository.save(new Product("Wireless Mouse", "electronics", new BigDecimal("29.99"), 200));

        // BUG enabler: 500 users × 10 orders each = 5000 orders
        // ReportService.generateUserReport() does: findAll users → for each user → findByUserId
        // = 1 query (users) + 500 queries (orders per user) = 501 queries per report call!
        for (int i = 1; i <= 500; i++) {
            User user = userRepository.save(new User("User-" + i, "user" + i + "@example.com"));
            for (int j = 0; j < 10; j++) {
                String product = products[j % products.length];
                BigDecimal amount = BigDecimal.valueOf(10 + (i * j) % 990);
                orderRepository.save(new Order(user, product, amount));
            }
        }

        log.info("Seeded 500 users, 5000 orders. Report endpoint will be SLOW (N+1).");
    }
}
