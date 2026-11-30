package com.example.videogamesshop.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.example.videogamesshop.dto.game.GameCatalogResponse;
import com.example.videogamesshop.dto.user.UserFullResponse;
import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.entity.Developer;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MapperTests {

    private final CategoryMapper categoryMapper = new CategoryMapper();
    private final GameMapper gameMapper = new GameMapper(categoryMapper);
    private final UserMapper userMapper = new UserMapper(gameMapper);

    @Test
    void shouldMapGameAndUserLibraryConsistently() {
        Developer developer = new Developer();
        developer.setId(1L);
        developer.setName("Supergiant Games");

        Publisher publisher = new Publisher();
        publisher.setId(2L);
        publisher.setName("Supergiant");

        Category category = new Category();
        category.setId(3L);
        category.setName("Roguelike");

        Game game = new Game();
        game.setId(10L);
        game.setTitle("Hades");
        game.setPrice(new BigDecimal("24.99"));
        game.setReleaseDate(LocalDate.of(2020, 9, 17));
        game.setDescription("Action RPG");
        game.setDeveloper(developer);
        game.setPublisher(publisher);
        game.setCategories(Set.of(category));

        User user = new User();
        user.setId(5L);
        user.setUsername("player_one");
        user.setRole(UserRole.USER);
        user.getGames().add(game);

        GameCatalogResponse catalogDto = gameMapper.toCatalogResponse(game);
        UserFullResponse userDto = userMapper.toFullResponse(user);

        assertEquals("Hades", catalogDto.getTitle());
        assertEquals(new BigDecimal("24.99"), catalogDto.getPrice());
        assertEquals("Supergiant Games", catalogDto.getDeveloperName());
        assertEquals("Supergiant", catalogDto.getPublisherName());
        assertEquals(1, catalogDto.getCategories().size());

        assertNotNull(userDto);
        assertEquals(1, userDto.getGames().size());
        assertEquals(catalogDto, userDto.getGames().get(0));
    }
}
