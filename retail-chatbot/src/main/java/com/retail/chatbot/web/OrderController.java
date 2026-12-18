package com.retail.chatbot.web;

import com.retail.chatbot.service.OrderService;
import com.retail.chatbot.web.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<OrderResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return orders.list(CustomerController.id(jwt));
    }

    @GetMapping("/{orderNumber}")
    public OrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable("orderNumber") String orderNumber) {
        return orders.get(CustomerController.id(jwt), orderNumber);
    }

    @PostMapping("/{orderNumber}/returns")
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse requestReturn(@AuthenticationPrincipal Jwt jwt,
                                        @PathVariable("orderNumber") String orderNumber,
                                        @Valid @RequestBody ReturnCreate request) {
        return orders.requestReturn(CustomerController.id(jwt), orderNumber, request.reason());
    }
}
