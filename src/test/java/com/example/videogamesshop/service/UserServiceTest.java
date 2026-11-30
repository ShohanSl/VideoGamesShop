package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.dto.user.UserCreateRequest;
import com.example.videogamesshop.dto.user.UserFullResponse;
import com.example.videogamesshop.dto.user.UserShortResponse;
import com.example.videogamesshop.dto.user.UserUpdateRequest;
import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.exception.DuplicateResourceException;
import com.example.videogamesshop.exception.GameNotFoundException;
import com.example.videogamesshop.exception.UserNotFoundException;
import com.example.videogamesshop.mapper.UserMapper;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldReturnAllUsers() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);
        UserShortResponse shortResponse = new UserShortResponse();
        shortResponse.setId(1L);
        shortResponse.setUsername("alice");
        when(userRepository.findAllByRoleOrderByUsernameAsc(UserRole.USER)).thenReturn(List.of(user));
        when(userMapper.toShortResponse(user)).thenReturn(shortResponse);

        List<UserShortResponse> result = userService.getAllUsers();

        assertEquals(1, result.size());
        assertEquals("alice", result.get(0).getUsername());
    }

    @Test
    void shouldReturnUserById() {
        User user = new User();
        user.setId(2L);
        user.setUsername("bob");
        user.setRole(UserRole.USER);
        UserFullResponse fullResponse = new UserFullResponse();
        fullResponse.setId(2L);
        fullResponse.setUsername("bob");
        when(userRepository.findByIdAndRoleWithGames(2L, UserRole.USER)).thenReturn(Optional.of(user));
        when(userMapper.toFullResponse(user)).thenReturn(fullResponse);

        UserFullResponse result = userService.getUserById(2L);

        assertEquals(2L, result.getId());
        assertEquals("bob", result.getUsername());
    }

    @Test
    void shouldCreateUser() {
        UserCreateRequest request = new UserCreateRequest();
        request.setUsername("player_one");
        request.setPassword("StrongPass123!");
        User mapped = new User();
        User saved = new User();
        saved.setId(1L);
        saved.setUsername("player_one");
        saved.setPasswordHash("encoded-password");
        saved.setRole(UserRole.USER);
        UserFullResponse fullResponse = new UserFullResponse();
        fullResponse.setId(1L);
        fullResponse.setUsername("player_one");

        when(userRepository.existsByUsernameIgnoreCase("player_one")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(mapped);
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("encoded-password");
        when(userRepository.save(mapped)).thenReturn(saved);
        when(userMapper.toFullResponse(saved)).thenReturn(fullResponse);

        UserFullResponse result = userService.createUser(request);

        assertEquals(1L, result.getId());
        assertEquals("player_one", result.getUsername());
        verify(passwordEncoder).encode("StrongPass123!");
    }

    @Test
    void shouldRejectDuplicateUsernameOnCreate() {
        UserCreateRequest request = new UserCreateRequest();
        request.setUsername("player_one");
        request.setPassword("StrongPass123!");
        when(userRepository.existsByUsernameIgnoreCase("player_one")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.createUser(request));
    }

    @Test
    void shouldUpdateUser() {
        User user = new User();
        user.setId(3L);
        user.setUsername("old_name");
        user.setRole(UserRole.USER);
        UserUpdateRequest request = new UserUpdateRequest();
        request.setUsername("new_name");
        request.setPassword("NewStrongPass123!");
        UserFullResponse fullResponse = new UserFullResponse();
        fullResponse.setId(3L);
        fullResponse.setUsername("new_name");

        when(userRepository.findByIdAndRole(3L, UserRole.USER)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsernameIgnoreCase("new_name")).thenReturn(false);
        when(passwordEncoder.encode("NewStrongPass123!")).thenReturn("encoded-new-password");
        when(userMapper.toFullResponse(user)).thenReturn(fullResponse);

        UserFullResponse result = userService.updateUser(3L, request);

        assertEquals("new_name", result.getUsername());
        assertEquals("encoded-new-password", user.getPasswordHash());
    }

    @Test
    void shouldAddGameToUser() {
        User user = new User();
        user.setId(1L);
        user.setRole(UserRole.USER);
        Game game = new Game();
        game.setId(2L);
        CartItem cartItem = new CartItem();
        cartItem.setId(10L);
        cartItem.setUser(user);
        cartItem.setGame(game);
        when(userRepository.findByIdAndRole(1L, UserRole.USER)).thenReturn(Optional.of(user));
        when(gameRepository.findById(2L)).thenReturn(Optional.of(game));
        when(cartRepository.findByUserIdAndGameId(1L, 2L)).thenReturn(Optional.of(cartItem));

        userService.addGameToUser(1L, 2L);

        assertEquals(1, user.getGames().size());
        assertSame(user, game.getLibraries().iterator().next());
        verify(cartRepository).delete(cartItem);
    }

    @Test
    void shouldThrowWhenAddingMissingGameToUser() {
        User user = new User();
        user.setId(1L);
        user.setRole(UserRole.USER);
        when(userRepository.findByIdAndRole(1L, UserRole.USER)).thenReturn(Optional.of(user));
        when(gameRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class, () -> userService.addGameToUser(1L, 99L));
    }

    @Test
    void shouldRemoveGameFromUser() {
        User user = new User();
        user.setId(4L);
        user.setRole(UserRole.USER);
        Game game = new Game();
        game.setId(5L);
        user.addGame(game);
        when(userRepository.findByIdAndRole(4L, UserRole.USER)).thenReturn(Optional.of(user));
        when(gameRepository.findById(5L)).thenReturn(Optional.of(game));

        userService.removeGameFromUser(4L, 5L);

        assertEquals(0, user.getGames().size());
        assertEquals(0, game.getLibraries().size());
    }

    @Test
    void shouldThrowWhenRemovingGameFromMissingUser() {
        when(userRepository.findByIdAndRole(77L, UserRole.USER)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.removeGameFromUser(77L, 5L));
    }

    @Test
    void shouldDeleteUserAndCleanupRelations() {
        User user = new User();
        user.setId(1L);
        user.setRole(UserRole.USER);
        Game game = new Game();
        game.getLibraries().add(user);
        user.getGames().add(game);
        when(userRepository.findByIdAndRole(1L, UserRole.USER)).thenReturn(Optional.of(user));

        userService.deleteUser(1L);

        assertEquals(0, game.getLibraries().size());
        verify(userRepository).delete(user);
    }

    @Test
    void shouldThrowWhenUserMissing() {
        when(userRepository.findByIdAndRoleWithGames(50L, UserRole.USER)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUserById(50L));
    }

    @Test
    void shouldThrowWhenDeletingMissingUser() {
        when(userRepository.findByIdAndRole(51L, UserRole.USER)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(51L));
    }
}
