package com.example.videogamesshop.service;

import com.example.videogamesshop.dto.cart.CartResponse;
import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.GameNotFoundException;
import com.example.videogamesshop.exception.UserNotFoundException;
import com.example.videogamesshop.mapper.CartMapper;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.UserRepository;
import java.time.Instant;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final GameRepository gameRepository;
    private final OrderRepository orderRepository;
    private final CartMapper cartMapper;

    public CartResponse getCart(Long userId) {
        ensureUserExists(userId);
        return cartMapper.toCartResponse(cartRepository.findAllByUserIdWithGameDetails(userId));
    }

    @Transactional
    public CartResponse addItem(Long userId, Long gameId) {
        User user = userRepository.findByIdWithGames(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));

        if (user.getGames().contains(game)) {
            throw new ConflictException("Game is already in your library: " + game.getTitle());
        }
        if (cartRepository.existsByUserIdAndGameId(userId, gameId)) {
            throw new ConflictException("Game is already in your cart: " + game.getTitle());
        }
        Set<Long> pendingGameIds = orderRepository.findPendingGameIdsByUserId(userId);
        if (pendingGameIds.contains(gameId)) {
            throw new ConflictException("Game is already in an unpaid order: " + game.getTitle());
        }

        CartItem item = new CartItem();
        item.setUser(user);
        item.setGame(game);
        item.setAddedAt(Instant.now());
        cartRepository.save(item);

        return cartMapper.toCartResponse(cartRepository.findAllByUserIdWithGameDetails(userId));
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long gameId) {
        ensureUserExists(userId);
        cartRepository.findByUserIdAndGameId(userId, gameId)
                .ifPresent(item -> {
                    cartRepository.delete(item);
                    cartRepository.flush();
                });
        return cartMapper.toCartResponse(cartRepository.findAllByUserIdWithGameDetails(userId));
    }

    @Transactional
    public void clearCart(Long userId) {
        ensureUserExists(userId);
        cartRepository.deleteAllByUserId(userId);
    }

    private void ensureUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
    }
}
