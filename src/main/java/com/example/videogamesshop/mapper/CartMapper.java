package com.example.videogamesshop.mapper;

import com.example.videogamesshop.dto.cart.CartItemResponse;
import com.example.videogamesshop.dto.cart.CartResponse;
import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Game;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CartMapper {

    public CartResponse toCartResponse(List<CartItem> items) {
        List<CartItemResponse> itemResponses = items.stream()
                .map(this::toItemResponse)
                .toList();
        BigDecimal total = items.stream()
                .map(item -> item.getGame().getPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new CartResponse(itemResponses, itemResponses.size(), total);
    }

    public CartItemResponse toItemResponse(CartItem item) {
        Game game = item.getGame();
        return new CartItemResponse(
                game.getId(),
                game.getTitle(),
                game.getPrice(),
                game.getDeveloper() != null ? game.getDeveloper().getName() : null,
                game.getPublisher() != null ? game.getPublisher().getName() : null,
                item.getAddedAt()
        );
    }
}
