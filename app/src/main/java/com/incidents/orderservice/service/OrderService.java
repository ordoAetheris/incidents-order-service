package com.incidents.orderservice.service;

import com.incidents.orderservice.entity.Order;
import com.incidents.orderservice.entity.User;
import com.incidents.orderservice.repository.OrderRepository;
import com.incidents.orderservice.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CacheService cacheService;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository, CacheService cacheService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.cacheService = cacheService;
    }

    @Transactional
    public Order createOrder(Long userId, String product, BigDecimal amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User not found: " + userId));
        Order order = new Order(user, product, amount);
        return orderRepository.save(order);
    }

    public Order getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Order not found: " + id));
    }

    public List<Order> getOrdersByUser(Long userId) {
        return orderRepository.findByUserId(userId);
    }

    public List<Order> getOrdersByStatus(Order.OrderStatus status) {
        return orderRepository.findByStatusWithUser(status);
    }

    @Transactional
    public Order updateStatus(Long id, Order.OrderStatus status) {
        Order order = getOrder(id);
        order.setStatus(status);
        return orderRepository.save(order);
    }
}
