package com.siddharth.commerce_order_engine.dto;

public record AuthResponse(
        String token,
        String email,
        String role
) {}
