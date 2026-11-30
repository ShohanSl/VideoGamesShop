package com.example.videogamesshop.service;

import com.example.videogamesshop.dto.order.OrderResponse;
import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Order;
import com.example.videogamesshop.entity.OrderItem;
import com.example.videogamesshop.entity.OrderStatus;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.exception.BusinessRuleException;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.OrderNotFoundException;
import com.example.videogamesshop.exception.UserNotFoundException;
import com.example.videogamesshop.mapper.OrderMapper;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.UserRepository;
import com.example.videogamesshop.security.JwtPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse createOrderFromCart(Long userId) {
        User user = userRepository.findByIdWithGames(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        List<CartItem> cartItems = cartRepository.findAllByUserIdWithGameDetails(userId);
        if (cartItems.isEmpty()) {
            throw new BusinessRuleException("Cannot create order with an empty cart");
        }

        Set<Long> pendingGameIds = orderRepository.findPendingGameIdsByUserId(userId);

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        order.setCreatedAt(Instant.now());

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            Game game = cartItem.getGame();
            if (user.getGames().contains(game)) {
                throw new ConflictException("Game is already in your library: " + game.getTitle());
            }
            if (pendingGameIds.contains(game.getId())) {
                throw new ConflictException(
                        "Game is already in an unpaid order: " + game.getTitle());
            }
            OrderItem item = new OrderItem();
            item.setGame(game);
            item.setGameTitle(game.getTitle());
            item.setUnitPrice(game.getPrice());
            order.addItem(item);
            totalAmount = totalAmount.add(game.getPrice());
        }
        order.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));

        Order savedOrder = orderRepository.save(order);
        cartRepository.deleteAllByUserId(userId);
        return orderMapper.toResponse(savedOrder);
    }

    @Transactional
    public OrderResponse payOrder(Long orderId, JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (!order.getUser().getId().equals(principal.userId())) {
            throw new AccessDeniedException("Access is denied");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Only pending orders can be paid");
        }

        User user = userRepository.findByIdWithGames(principal.userId())
                .orElseThrow(() -> new UserNotFoundException(principal.userId()));

        for (OrderItem item : order.getItems()) {
            Game game = item.getGame();
            if (game == null) {
                throw new ConflictException(
                        "Game is no longer available for purchase: " + item.getGameTitle());
            }
            if (user.getGames().contains(game)) {
                throw new ConflictException("Game is already in your library: " + game.getTitle());
            }
        }

        for (OrderItem item : order.getItems()) {
            user.addGame(item.getGame());
        }
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(Instant.now());

        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (!principal.isAdmin() && !order.getUser().getId().equals(principal.userId())) {
            throw new AccessDeniedException("Access is denied");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Only pending orders can be cancelled");
        }

        order.setStatus(OrderStatus.CANCELLED);
        return orderMapper.toResponse(order);
    }

    public List<OrderResponse> getOrdersForUser(Long userId) {
        return orderRepository.findAllByUserIdWithItems(userId).stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllWithItems().stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    public OrderResponse getOrderById(Long orderId, JwtPrincipal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (!principal.isAdmin() && !order.getUser().getId().equals(principal.userId())) {
            throw new AccessDeniedException("Access is denied");
        }
        return orderMapper.toResponse(order);
    }
}
