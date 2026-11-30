package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.dto.order.OrderResponse;
import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Order;
import com.example.videogamesshop.entity.OrderItem;
import com.example.videogamesshop.entity.OrderStatus;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.exception.BusinessRuleException;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.mapper.OrderMapper;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.UserRepository;
import com.example.videogamesshop.security.JwtPrincipal;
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
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private OrderMapper orderMapper = new OrderMapper();

    @InjectMocks
    private OrderService orderService;

    @Test
    void shouldCreatePendingOrderFromCartWithoutUnlockingLibraryYet() {
        User user = new User();
        user.setId(1L);
        user.setUsername("buyer");
        user.setRole(UserRole.USER);

        Game game1 = new Game();
        game1.setId(10L);
        game1.setTitle("Hades");
        game1.setPrice(new BigDecimal("24.99"));

        Game game2 = new Game();
        game2.setId(20L);
        game2.setTitle("Portal 2");
        game2.setPrice(new BigDecimal("9.99"));

        List<CartItem> cartItems = List.of(
                new CartItem(1L, user, game1, Instant.now()),
                new CartItem(2L, user, game2, Instant.now())
        );

        when(userRepository.findByIdWithGames(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findAllByUserIdWithGameDetails(1L)).thenReturn(cartItems);
        when(orderRepository.findPendingGameIdsByUserId(1L)).thenReturn(Set.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        OrderResponse response = orderService.createOrderFromCart(1L);

        assertEquals(100L, response.id());
        assertEquals(OrderStatus.PENDING, response.status());
        assertEquals(new BigDecimal("34.98"), response.totalAmount());
        assertEquals(2, response.items().size());
        assertFalse(user.getGames().contains(game1));
        assertFalse(user.getGames().contains(game2));
        verify(cartRepository).deleteAllByUserId(1L);
    }

    @Test
    void shouldRejectCheckoutWhenCartIsEmpty() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findByIdWithGames(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findAllByUserIdWithGameDetails(1L)).thenReturn(List.of());

        assertThrows(BusinessRuleException.class, () -> orderService.createOrderFromCart(1L));
    }

    @Test
    void shouldPayPendingOrderAndUnlockGamesInLibrary() {
        User user = new User();
        user.setId(1L);
        user.setUsername("buyer");
        Game game = new Game();
        game.setId(10L);
        game.setTitle("Hades");
        game.setPrice(new BigDecimal("24.99"));

        Order order = new Order();
        order.setId(55L);
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(new BigDecimal("24.99"));
        order.setCreatedAt(Instant.now());
        OrderItem item = new OrderItem();
        item.setId(1L);
        item.setGame(game);
        item.setGameTitle("Hades");
        item.setUnitPrice(new BigDecimal("24.99"));
        order.addItem(item);

        when(orderRepository.findByIdWithItems(55L)).thenReturn(Optional.of(order));
        when(userRepository.findByIdWithGames(1L)).thenReturn(Optional.of(user));

        OrderResponse response = orderService.payOrder(55L, new JwtPrincipal(1L, "buyer", "USER"));

        assertEquals(OrderStatus.PAID, response.status());
        assertNotNull(response.paidAt());
        assertTrue(user.getGames().contains(game));
    }

    @Test
    void shouldRejectPayingNonPendingOrder() {
        User user = new User();
        user.setId(1L);
        Order order = new Order();
        order.setId(55L);
        order.setUser(user);
        order.setStatus(OrderStatus.PAID);

        when(orderRepository.findByIdWithItems(55L)).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class,
                () -> orderService.payOrder(55L, new JwtPrincipal(1L, "buyer", "USER")));
    }

    @Test
    void shouldDenyAccessToAnotherUsersOrder() {
        User owner = new User();
        owner.setId(2L);
        owner.setUsername("owner");
        Order order = new Order();
        order.setId(55L);
        order.setUser(owner);

        when(orderRepository.findByIdWithItems(55L)).thenReturn(Optional.of(order));

        JwtPrincipal stranger = new JwtPrincipal(99L, "stranger", "USER");
        assertThrows(AccessDeniedException.class, () -> orderService.getOrderById(55L, stranger));
    }
}
