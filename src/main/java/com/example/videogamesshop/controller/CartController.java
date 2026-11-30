package com.example.videogamesshop.controller;

import com.example.videogamesshop.dto.cart.CartResponse;
import com.example.videogamesshop.security.JwtPrincipal;
import com.example.videogamesshop.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Validated
@Tag(name = "Cart", description = "Shopping cart operations for the authenticated user")
public class CartController {

    private final CartService cartService;

    @GetMapping
    @Operation(summary = "Get current user's shopping cart")
    public CartResponse getCart(@AuthenticationPrincipal JwtPrincipal principal) {
        return cartService.getCart(requireUserId(principal));
    }

    @PostMapping("/items/{gameId}")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a game to shopping cart")
    public CartResponse addItem(
            @PathVariable @Positive(message = "Game id must be positive") Long gameId,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return cartService.addItem(requireUserId(principal), gameId);
    }

    @DeleteMapping("/items/{gameId}")
    @Operation(summary = "Remove a game from shopping cart")
    public CartResponse removeItem(
            @PathVariable @Positive(message = "Game id must be positive") Long gameId,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return cartService.removeItem(requireUserId(principal), gameId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Clear all items from shopping cart")
    public void clearCart(@AuthenticationPrincipal JwtPrincipal principal) {
        cartService.clearCart(requireUserId(principal));
    }

    private Long requireUserId(JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return principal.userId();
    }
}
