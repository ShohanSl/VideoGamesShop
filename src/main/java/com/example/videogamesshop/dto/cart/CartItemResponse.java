package com.example.videogamesshop.dto.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Item in the authenticated user's shopping cart")
public record CartItemResponse(
        Long gameId,
        String title,
        BigDecimal price,
        String developerName,
        String publisherName,
        Instant addedAt
) {
}
