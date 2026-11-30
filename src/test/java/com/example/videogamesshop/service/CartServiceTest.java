package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.dto.cart.CartResponse;
import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.mapper.CartMapper;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private OrderRepository orderRepository;

    @Spy
    private CartMapper cartMapper = new CartMapper();

    @InjectMocks
    private CartService cartService;

    @Test
    void shouldAddGameToCartAndComputeTotal() {
        User user = new User();
        user.setId(1L);
        Game game = new Game();
        game.setId(10L);
        game.setTitle("Hades");
        game.setPrice(new BigDecimal("24.99"));

        CartItem savedItem = new CartItem(100L, user, game, Instant.now());

        when(userRepository.findByIdWithGames(1L)).thenReturn(Optional.of(user));
        when(gameRepository.findById(10L)).thenReturn(Optional.of(game));
        when(cartRepository.existsByUserIdAndGameId(1L, 10L)).thenReturn(false);
        when(orderRepository.findPendingGameIdsByUserId(1L)).thenReturn(Set.of());
        when(cartRepository.findAllByUserIdWithGameDetails(1L)).thenReturn(List.of(savedItem));

        CartResponse response = cartService.addItem(1L, 10L);

        verify(cartRepository).save(any(CartItem.class));
        assertEquals(1, response.itemCount());
        assertEquals(new BigDecimal("24.99"), response.totalAmount());
    }

    @Test
    void shouldRejectAddingAlreadyOwnedGameToCart() {
        User user = new User();
        user.setId(1L);
        Game game = new Game();
        game.setId(10L);
        game.setTitle("Hades");
        user.addGame(game);

        when(userRepository.findByIdWithGames(1L)).thenReturn(Optional.of(user));
        when(gameRepository.findById(10L)).thenReturn(Optional.of(game));

        assertThrows(ConflictException.class, () -> cartService.addItem(1L, 10L));
    }

    @Test
    void shouldRejectAddingGameAlreadyInPendingOrder() {
        User user = new User();
        user.setId(1L);
        Game game = new Game();
        game.setId(10L);
        game.setTitle("Hades");

        when(userRepository.findByIdWithGames(1L)).thenReturn(Optional.of(user));
        when(gameRepository.findById(10L)).thenReturn(Optional.of(game));
        when(cartRepository.existsByUserIdAndGameId(1L, 10L)).thenReturn(false);
        when(orderRepository.findPendingGameIdsByUserId(1L)).thenReturn(Set.of(10L));

        assertThrows(ConflictException.class, () -> cartService.addItem(1L, 10L));
    }
}
