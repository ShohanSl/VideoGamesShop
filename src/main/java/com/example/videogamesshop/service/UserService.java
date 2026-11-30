package com.example.videogamesshop.service;

import com.example.videogamesshop.dto.user.UserCreateRequest;
import com.example.videogamesshop.dto.user.UserFullResponse;
import com.example.videogamesshop.dto.user.UserShortResponse;
import com.example.videogamesshop.dto.user.UserUpdateRequest;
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
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final GameRepository gameRepository;
    private final CartRepository cartRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public List<UserShortResponse> getAllUsers() {
        return userRepository.findAllByRoleOrderByUsernameAsc(UserRole.USER).stream()
                .map(userMapper::toShortResponse)
                .toList();
    }

    public UserFullResponse getUserById(Long id) {
        User user = userRepository.findByIdAndRoleWithGames(id, UserRole.USER)
                .orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toFullResponse(user);
    }

    public UserFullResponse getCurrentUserProfile(Long id) {
        User user = userRepository.findByIdWithGames(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toFullResponse(user);
    }

    @Transactional
    public UserFullResponse createUser(UserCreateRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }
        User user = userMapper.toEntity(request);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRole.USER);
        User saved = userRepository.save(user);
        return userMapper.toFullResponse(saved);
    }

    @Transactional
    public UserFullResponse updateUser(Long id, UserUpdateRequest request) {
        User user = findRegularUserById(id);
        if (request.getUsername() != null) {
            String normalizedUsername = request.getUsername().trim();
            if (!normalizedUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
                throw new DuplicateResourceException("Username already exists: " + normalizedUsername);
            }
            user.setUsername(normalizedUsername);
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        return userMapper.toFullResponse(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = findRegularUserById(id);
        for (Game game : user.getGames()) {
            game.getLibraries().remove(user);
        }
        userRepository.delete(user);
    }

    @Transactional
    public void addGameToUser(Long userId, Long gameId) {
        updateUserGameRelation(userId, gameId, true);
    }

    @Transactional
    public void removeGameFromUser(Long userId, Long gameId) {
        updateUserGameRelation(userId, gameId, false);
    }

    private void updateUserGameRelation(Long userId, Long gameId, boolean attachGame) {
        User user = findRegularUserById(userId);
        Game game = findGameById(gameId);
        if (attachGame) {
            user.addGame(game);
            cartRepository.findByUserIdAndGameId(userId, gameId)
                    .ifPresent(cartRepository::delete);
            return;
        }
        user.removeGame(game);
    }

    private User findRegularUserById(Long id) {
        return userRepository.findByIdAndRole(id, UserRole.USER)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private Game findGameById(Long id) {
        return gameRepository.findById(id)
                .orElseThrow(() -> new GameNotFoundException(id));
    }
}
