package com.incidents.orderservice.controller;

import com.incidents.orderservice.entity.Order;
import com.incidents.orderservice.entity.Product;
import com.incidents.orderservice.service.OrderService;
import com.incidents.orderservice.service.ProductService;
import com.incidents.orderservice.service.ReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.*;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;
    private final ReportService reportService;
    private final ProductService productService;

    public OrderController(OrderService orderService, ReportService reportService, ProductService productService) {
        this.orderService = orderService;
        this.reportService = reportService;
        this.productService = productService;
    }

    @PostMapping("/orders")
    public ResponseEntity<Order> createOrder(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(body.get("userId").toString());
        String product = body.get("product").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Order order = orderService.createOrder(userId, product, amount);
        return ResponseEntity.created(URI.create("/api/orders/" + order.getId())).body(order);
    }

    @GetMapping("/orders/{id}")
    public Order getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @GetMapping("/orders/user/{userId}")
    public List<Order> getOrdersByUser(@PathVariable Long userId) {
        return orderService.getOrdersByUser(userId);
    }

    @PutMapping("/orders/{id}/status")
    public Order updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Order.OrderStatus status = Order.OrderStatus.valueOf(body.get("status"));
        return orderService.updateStatus(id, status);
    }

    @GetMapping("/reports/users")
    public List<Map<String, Object>> userReport() {
        return reportService.generateUserReport();
    }

    @GetMapping("/products/featured")
    public List<Product> featuredProducts() {
        return productService.getFeaturedProducts();
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "order-service");
    }
}
