package com.caching.controller;

import com.caching.dto.UserOrdersDTO;
import com.caching.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 4. ENDPOINT TO GET ALL USERS, CORRESPONDING ORDERS, AND THE PRODUCTS IN EACH ORDER (FAST)
     */
    @GetMapping("/orders")
    public ResponseEntity<List<UserOrdersDTO>> getAllUsersOrders() {
        return ResponseEntity.ok(userService.getAllUsersOrdersFast());
    }
}
