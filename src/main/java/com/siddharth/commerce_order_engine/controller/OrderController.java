package com.siddharth.commerce_order_engine.controller;

import com.siddharth.commerce_order_engine.dto.CreateOrderRequest;
import com.siddharth.commerce_order_engine.dto.OrderResponse;
import com.siddharth.commerce_order_engine.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader(value = "X-Customer-Email", required = false) String customerEmailHyphen,
            @RequestHeader(value = "X-Customer_Email", required = false) String customerEmailUnderscore,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {

        String customerEmail = resolveCustomerEmail(customerEmailHyphen, customerEmailUnderscore);
        OrderResponse response = orderService.placeOrder(idempotencyKey, request, customerEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private String resolveCustomerEmail(String hyphenHeader, String underscoreHeader) {
        String candidate = (hyphenHeader != null && !hyphenHeader.isBlank())
                ? hyphenHeader
                : underscoreHeader;
        if (candidate == null || candidate.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Required request header 'X-Customer-Email' is missing"
            );
        }
        return candidate.trim();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id){
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrdersByCustomer(
            @RequestParam("email") @Email String email) {
        return ResponseEntity.ok(orderService.getOrderByCustomer(email));
    }
}