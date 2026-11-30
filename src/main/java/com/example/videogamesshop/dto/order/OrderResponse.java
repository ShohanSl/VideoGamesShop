package com.example.videogamesshop.dto.order;

import com.example.videogamesshop.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Schema(description = "Order summary with purchased items")
public record OrderResponse(
        Long id,
        Long userId,
        String username,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant paidAt,
        List<OrderItemResponse> items
) {
}
