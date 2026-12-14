package com.siddharth.commerce_order_engine.dto;

import com.siddharth.commerce_order_engine.model.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        String customerEmail,
        OrderStatus status,
        BigDecimal totalAmount,
        List<OrderItemResponse> items,
        LocalDateTime createdAt
) {}
