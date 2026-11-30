package com.example.videogamesshop.dto.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Shopping cart contents and summary")
public record CartResponse(
        List<CartItemResponse> items,
        int itemCount,
        BigDecimal totalAmount
) {
}
