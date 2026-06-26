package com.caching.service;

import com.caching.dto.OrderDTO;
import com.caching.dto.UserOrdersDTO;
import com.caching.model.User;
import com.caching.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * 4. ENDPOINT TO GET ALL USERS, CORRESPONDING ORDERS, AND THE PRODUCTS IN EACH ORDER (FAST)
     * Optimized using JOIN FETCH to retrieve users and orders in 1 query, and batch-fetching
     * (spring.jpa.properties.hibernate.default_batch_fetch_size=50) to fetch nested products in bulk.
     */
    @Transactional(readOnly = true)
    public List<UserOrdersDTO> getAllUsersOrdersFast() {
        List<User> users = userRepository.findAllUsersWithOrders();

        return users.stream().map(user -> {
            List<OrderDTO> orderDTOs = user.getOrders().stream().map(order -> {
                // Fetching products (loaded in batches by Hibernate to prevent N+1 queries)
                List<OrderDTO.OrderProductDTO> productDTOs = order.getProducts().stream()
                        .map(p -> OrderDTO.OrderProductDTO.builder()
                                .productName(p.getName())
                                .price(p.getPrice())
                                .build())
                        .collect(Collectors.toList());

                // Calculate order total price
                double total = productDTOs.stream()
                        .mapToDouble(OrderDTO.OrderProductDTO::getPrice)
                        .sum();

                return OrderDTO.builder()
                        .orderId(order.getId())
                        .orderStatus(order.getOrderStatus())
                        .products(productDTOs)
                        .total(total)
                        .build();
            }).collect(Collectors.toList());

            return UserOrdersDTO.builder()
                    .username(user.getUsername())
                    .orders(orderDTOs)
                    .build();
        }).collect(Collectors.toList());
    }
}
