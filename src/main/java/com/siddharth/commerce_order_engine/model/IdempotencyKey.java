package com.siddharth.commerce_order_engine.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "idempotency_keys", uniqueConstraints = @UniqueConstraint(name = "uk_idempotency_key",
        columnNames = "idempotency_key"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false,length = 128)
    private String idempotencyKey;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "created_at", nullable = false,updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate(){
        this.createdAt = Instant.now();
    }

    @Builder
    public IdempotencyKey(String idempotencyKey, Long orderId){
        this.idempotencyKey = idempotencyKey;
        this.orderId = orderId;
        this.createdAt = Instant.now();
    }

    public static IdempotencyKey of(String idempotencyKey, Long orderId){
        return new IdempotencyKey(idempotencyKey, orderId);
    }
}
