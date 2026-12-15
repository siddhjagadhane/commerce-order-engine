package com.siddharth.commerce_order_engine.service;

import com.siddharth.commerce_order_engine.dto.*;
import com.siddharth.commerce_order_engine.exception.InsufficientStockException;
import com.siddharth.commerce_order_engine.exception.ResourceNotFoundException;
import com.siddharth.commerce_order_engine.model.Order;
import com.siddharth.commerce_order_engine.model.OrderItem;
import com.siddharth.commerce_order_engine.model.Product;
import com.siddharth.commerce_order_engine.model.OrderStatus;
import com.siddharth.commerce_order_engine.repository.OrderRepository;
import com.siddharth.commerce_order_engine.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    @Transactional

    public OrderResponse placeOrder(CreateOrderRequest request, String customerEmail){
        Order order = Order.builder()
                .customerEmail(customerEmail)
                .status(OrderStatus.CONFIRMED)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        List<OrderItemRequest> sortedItems = request.items().stream()
                .sorted(Comparator.comparing(OrderItemRequest:: productId))
                .toList();

        for(OrderItemRequest itemReq : sortedItems){
            Product product = productRepository.findByIdWithLock(itemReq.productId())
                    .orElseThrow(()-> new ResourceNotFoundException( "Product not found with id: " + itemReq.productId()));

            if(product.getStockQuantity()< itemReq.quantity()){
                throw new InsufficientStockException("Insufficient stock for product '" + product.getName() + "'. Available: " +
                        product.getStockQuantity() + ", requested: " + itemReq.quantity());
            }

            product.setStockQuantity(product.getStockQuantity() - itemReq.quantity());
            BigDecimal lineTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemReq.quantity()));
            totalAmount = totalAmount.add(lineTotal);

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemReq.quantity())
                    .unitPrice(product.getPrice())
                    .build();

            order.addItem(orderItem);
        }
        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);
        return toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id){
        Order order= orderRepository.findByIdWithItems(id)
                .orElseThrow(()-> new ResourceNotFoundException("Order not found with id: " + id));
        return toResponse(order);
    }

    @Transactional
    public List<OrderResponse> getOrderByCustomer(String email){
        return orderRepository.findByCustomerEmailWithItems(email)
                .stream()
                .map(this::toResponse)
                .toList();
    }
    private OrderResponse toResponse(Order order){
        List<OrderItemResponse> itemResponse = order.getItems().stream()
                .map(item-> new OrderItemResponse(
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
