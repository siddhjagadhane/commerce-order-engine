package com.siddharth.commerce_order_engine.service;

import com.siddharth.commerce_order_engine.dto.*;
import com.siddharth.commerce_order_engine.exception.InsufficientStockException;
import com.siddharth.commerce_order_engine.exception.ResourceNotFoundException;
import com.siddharth.commerce_order_engine.model.*;
import com.siddharth.commerce_order_engine.repository.OrderRepository;
import com.siddharth.commerce_order_engine.repository.ProductRepository;
import com.siddharth.commerce_order_engine.repository.IdempotencyKeyRepository;
import jakarta.persistence.criteria.CriteriaBuilder;
import lombok.RequiredArgsConstructor;
import org.aspectj.weaver.ast.Or;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    @Transactional
    public OrderResponse placeOrder(String idempotencyKey, CreateOrderRequest request, String customerEmail) {
        // 1. Return existing order on duplicate Idempotency-Key
        Optional<IdempotencyKey> existing = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return getOrderById(existing.get().getOrderId());
        }

        // 2. Merge duplicate productIds and sort ascending
        Map<Long, Integer> quantitiesByProductId = new TreeMap<>();
        for (OrderItemRequest itemReq : request.items()) {
            quantitiesByProductId.merge(itemReq.productId(), itemReq.quantity(), Integer::sum);
        }

        Order order = Order.builder()
                .customerEmail(customerEmail)
                .status(OrderStatus.CONFIRMED)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 3. Lock each product once, validate stock, decrement, and build OrderItems
        for (Map.Entry<Long, Integer> entry : quantitiesByProductId.entrySet()) {
            Long productId = entry.getKey();
            int requestedQty = entry.getValue();

            Product product = productRepository.findByIdWithLock(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

            if (product.getStockQuantity() < requestedQty) {
                throw new InsufficientStockException(
                        "Insufficient stock for product '" + product.getName()
                                + "'. Available: " + product.getStockQuantity()
                                + ", requested: " + requestedQty);
            }

            product.setStockQuantity(product.getStockQuantity() - requestedQty);
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(requestedQty));
            totalAmount = totalAmount.add(lineTotal);

            order.addItem(OrderItem.builder()
                    .product(product)
                    .quantity(requestedQty)
                    .unitPrice(product.getPrice())
                    .build());
        }

        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);

        // 4. Persist Idempotency-Key inside the same ACID transaction
        idempotencyKeyRepository.save(IdempotencyKey.of(idempotencyKey, savedOrder.getId()));
        return toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findByIdWithItems(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrderByCustomer(String email) {
        return orderRepository.findByCustomerEmailWithItems(email)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return toResponse(order);
        }
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalArgumentException("Cannot cancel order in status: " + order.getStatus());
        }

        Map<Long, Integer> restoreQuantities = new TreeMap<>();
        for (OrderItem item : order.getItems()) {
            restoreQuantities.merge(item.getProduct().getId(), item.getQuantity(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : restoreQuantities.entrySet()) {
            Product lockedProduct = productRepository.findByIdWithLock(entry.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + entry.getKey()));
            lockedProduct.setStockQuantity(lockedProduct.getStockQuantity() + entry.getValue());
        }
        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);
        return toResponse(saved);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponse = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomerEmail(),
                order.getStatus(),
                order.getTotalAmount(),
                itemResponse,
                order.getCreatedAt()
        );
    }


}
