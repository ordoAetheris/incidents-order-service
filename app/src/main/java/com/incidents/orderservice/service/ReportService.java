package com.incidents.orderservice.service;

import com.incidents.orderservice.entity.Order;
import com.incidents.orderservice.entity.User;
import com.incidents.orderservice.repository.OrderRepository;
import com.incidents.orderservice.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public ReportService(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> generateUserReport() {
        List<User> users = userRepository.findAll();
        return users.stream().map(user -> {
            List<Order> orders = orderRepository.findByUserId(user.getId());
            BigDecimal total = orders.stream()
                    .map(Order::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return Map.<String, Object>of(
                    "userId", user.getId(),
                    "name", user.getName(),
                    "orderCount", orders.size(),
                    "totalAmount", total
            );
        }).collect(Collectors.toList());
    }
}
