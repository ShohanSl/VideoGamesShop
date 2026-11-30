package com.example.videogamesshop.mapper;

import com.example.videogamesshop.dto.game.GameCatalogResponse;
import com.example.videogamesshop.dto.user.UserCreateRequest;
import com.example.videogamesshop.dto.user.UserFullResponse;
import com.example.videogamesshop.dto.user.UserShortResponse;
import com.example.videogamesshop.dto.user.UserUpdateRequest;
import com.example.videogamesshop.entity.User;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {

    private final GameMapper gameMapper;

    public UserShortResponse toShortResponse(User user) {
        if (user == null) {
            return null;
        }
        UserShortResponse response = new UserShortResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        return response;
    }

    public UserFullResponse toFullResponse(User user) {
        if (user == null) {
            return null;
        }
        UserFullResponse response = new UserFullResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());

        if (user.getGames() != null && !user.getGames().isEmpty()) {
            List<GameCatalogResponse> gameDtos = user.getGames().stream()
                    .map(gameMapper::toCatalogResponse)
                    .toList();
            response.setGames(gameDtos);
        } else {
            response.setGames(List.of());
        }
        return response;
    }

    public User toEntity(UserCreateRequest request) {
        if (request == null) {
            return null;
        }
        User user = new User();
        user.setUsername(request.getUsername());
        return user;
    }

    public void updateEntity(User user, UserUpdateRequest request) {
        if (user == null || request == null) {
            return;
        }
        if (request.getUsername() != null) {
            user.setUsername(request.getUsername());
        }
    }
}
