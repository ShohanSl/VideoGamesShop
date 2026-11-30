package com.example.videogamesshop.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Purchased game item inside an order")
public record OrderItemResponse(
        Long id,
        Long gameId,
        String gameTitle,
        BigDecimal unitPrice
) {
}
