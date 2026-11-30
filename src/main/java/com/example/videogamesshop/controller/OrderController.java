package com.example.videogamesshop.controller;

import com.example.videogamesshop.dto.order.OrderResponse;
import com.example.videogamesshop.security.JwtPrincipal;
import com.example.videogamesshop.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Validated
@Tag(name = "Orders", description = "Checkout, payment, and order history operations")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a pending order from current user's shopping cart")
    public OrderResponse createOrderFromCart(@AuthenticationPrincipal JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return orderService.createOrderFromCart(principal.userId());
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Pay a pending order and unlock games in user's library")
    public OrderResponse payOrder(
            @PathVariable @Positive(message = "Order id must be positive") Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return orderService.payOrder(id, principal);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending order")
    public OrderResponse cancelOrder(
            @PathVariable @Positive(message = "Order id must be positive") Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return orderService.cancelOrder(id, principal);
    }

    @GetMapping("/my")
    @Operation(summary = "Get order history for current authenticated user")
    public List<OrderResponse> getMyOrders(@AuthenticationPrincipal JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return orderService.getOrdersForUser(principal.userId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order details by id")
    public OrderResponse getOrderById(
            @PathVariable @Positive(message = "Order id must be positive") Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return orderService.getOrderById(id, principal);
    }

    @GetMapping
    @Operation(summary = "Get all orders (admin only)")
    public List<OrderResponse> getAllOrders() {
        return orderService.getAllOrders();
    }
}
