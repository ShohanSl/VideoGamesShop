package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.dto.game.GameCatalogResponse;
import com.example.videogamesshop.dto.game.GameFullResponse;
import com.example.videogamesshop.dto.game.GameRequest;
import com.example.videogamesshop.dto.game.GameUpdateRequest;
import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.entity.Developer;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.exception.CategoryNotFoundException;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.DeveloperNotFoundException;
import com.example.videogamesshop.exception.GameNotFoundException;
import com.example.videogamesshop.exception.PublisherNotFoundException;
import com.example.videogamesshop.mapper.GameMapper;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.CategoryRepository;
import com.example.videogamesshop.repository.DeveloperRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.PublisherRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private GameRepository gameRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PublisherRepository publisherRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private GameMapper gameMapper;

    @InjectMocks
    private GameService gameService;

    @Test
    void shouldLoadAllCatalogWhenNoFiltersProvided() {
        var pageable = PageRequest.of(0, 10);
        Game game = new Game();
        game.setId(1L);
        GameCatalogResponse response = new GameCatalogResponse();
        response.setId(1L);
        var page = new PageImpl<>(List.of(game), pageable, 1);
        when(gameRepository.findAllWithDetails(pageable)).thenReturn(page);
        when(gameMapper.toCatalogResponse(game)).thenReturn(response);

        var result = gameService.getCatalog(null, null, null, null, pageable);

        assertEquals(1, result.getContent().size());
        verify(gameRepository).findAllWithDetails(pageable);
    }

    @Test
    void shouldReturnCatalogByCategories() {
        var pageable = PageRequest.of(0, 10);
        Game game = new Game();
        game.setId(2L);
        GameCatalogResponse response = new GameCatalogResponse();
        response.setId(2L);
        var page = new PageImpl<>(List.of(game), pageable, 1);
        when(gameRepository.findByCategoriesWithDetails(List.of(1L, 2L), pageable)).thenReturn(page);
        when(gameMapper.toCatalogResponse(game)).thenReturn(response);

        var result = gameService.getCatalog(List.of(1L, 2L), null, null, null, pageable);

        assertEquals(1, result.getContent().size());
        verify(gameRepository).findByCategoriesWithDetails(List.of(1L, 2L), pageable);
    }

    @Test
    void shouldReturnCatalogByFilters() {
        var pageable = PageRequest.of(1, 10);
        Game game = new Game();
        game.setId(8L);
        GameCatalogResponse response = new GameCatalogResponse();
        response.setId(8L);
        var page = new PageImpl<>(List.of(game), pageable, 11);
        when(gameRepository.findByFiltersWithDetails(List.of(3L), null, 5L, "war", pageable))
                .thenReturn(page);
        when(gameMapper.toCatalogResponse(game)).thenReturn(response);

        var result = gameService.getCatalog(List.of(3L), null, 5L, "war", pageable);

        assertEquals(1, result.getContent().size());
    }

    @Test
    void shouldReturnGameById() {
        Game game = new Game();
        game.setId(1L);
        GameFullResponse response = new GameFullResponse();
        response.setId(1L);
        when(gameRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(game));
        when(gameMapper.toFullResponse(game)).thenReturn(response);

        GameFullResponse result = gameService.getGameById(1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void shouldThrowWhenGameNotFound() {
        when(gameRepository.findByIdWithDetails(99L)).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class, () -> gameService.getGameById(99L));
    }

    @Test
    void shouldCreateGame() {
        GameRequest request = new GameRequest();
        request.setTitle("Cyberpunk 2077");
        request.setPrice(new BigDecimal("59.99"));
        request.setReleaseDate(LocalDate.of(2020, 12, 10));
        request.setDescription("Open world");
        request.setDeveloperId(1L);
        request.setPublisherId(2L);
        request.setCategoryIds(List.of(3L));

        Developer developer = new Developer();
        developer.setId(1L);
        Publisher publisher = new Publisher();
        publisher.setId(2L);
        Category category = new Category();
        category.setId(3L);
        Game mappedGame = new Game();
        Game savedGame = new Game();
        savedGame.setId(11L);
        GameFullResponse response = new GameFullResponse();
        response.setId(11L);

        when(developerRepository.findById(1L)).thenReturn(Optional.of(developer));
        when(publisherRepository.findById(2L)).thenReturn(Optional.of(publisher));
        when(categoryRepository.findAllById(any())).thenReturn(List.of(category));
        when(gameMapper.toEntity(request)).thenReturn(mappedGame);
        when(gameRepository.save(mappedGame)).thenReturn(savedGame);
        when(gameMapper.toFullResponse(savedGame)).thenReturn(response);

        GameFullResponse result = gameService.createGame(request);

        assertEquals(11L, result.getId());
        assertSame(developer, mappedGame.getDeveloper());
        assertSame(publisher, mappedGame.getPublisher());
        assertEquals(1, mappedGame.getCategories().size());
    }

    @Test
    void shouldThrowWhenCreatingGameWithMissingDeveloper() {
        GameRequest request = new GameRequest();
        request.setDeveloperId(1L);
        when(developerRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(DeveloperNotFoundException.class,
                () -> gameService.createGame(request));
    }

    @Test
    void shouldThrowWhenCreatingGameWithMissingPublisher() {
        GameRequest request = new GameRequest();
        request.setDeveloperId(1L);
        request.setPublisherId(2L);

        Developer developer = new Developer();
        developer.setId(1L);

        when(developerRepository.findById(1L)).thenReturn(Optional.of(developer));
        when(publisherRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(PublisherNotFoundException.class,
                () -> gameService.createGame(request));
    }

    @Test
    void shouldThrowWhenCreatingGameWithMissingCategory() {
        GameRequest request = new GameRequest();
        request.setDeveloperId(1L);
        request.setPublisherId(2L);
        request.setCategoryIds(List.of(3L));

        Developer developer = new Developer();
        developer.setId(1L);
        Publisher publisher = new Publisher();
        publisher.setId(2L);

        when(developerRepository.findById(1L)).thenReturn(Optional.of(developer));
        when(publisherRepository.findById(2L)).thenReturn(Optional.of(publisher));
        when(categoryRepository.findAllById(any())).thenReturn(List.of());

        assertThrows(CategoryNotFoundException.class,
                () -> gameService.createGame(request));
    }

    @Test
    void shouldUpdateCategoriesAndRelationsForGame() {
        Game game = new Game();
        game.setId(1L);
        Category oldCategory = new Category();
        oldCategory.setId(10L);
        oldCategory.setGames(new HashSet<>());
        oldCategory.getGames().add(game);
        game.setCategories(new HashSet<>(Set.of(oldCategory)));

        Category newCategory = new Category();
        newCategory.setId(20L);
        newCategory.setGames(new HashSet<>());

        Developer newDeveloper = new Developer();
        newDeveloper.setId(2L);
        Publisher newPublisher = new Publisher();
        newPublisher.setId(3L);

        GameUpdateRequest request = new GameUpdateRequest();
        request.setDeveloperId(2L);
        request.setPublisherId(3L);
        request.setCategoryIds(List.of(20L));

        GameFullResponse response = new GameFullResponse();
        response.setId(1L);

        when(gameRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(game));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(newDeveloper));
        when(publisherRepository.findById(3L)).thenReturn(Optional.of(newPublisher));
        when(categoryRepository.findAllById(any())).thenReturn(List.of(newCategory));
        when(gameMapper.toFullResponse(game)).thenReturn(response);

        GameFullResponse result = gameService.updateGame(1L, request);

        assertEquals(1L, result.getId());
        assertSame(newDeveloper, game.getDeveloper());
        assertSame(newPublisher, game.getPublisher());
        assertEquals(0, oldCategory.getGames().size());
        assertEquals(1, newCategory.getGames().size());
    }

    @Test
    void shouldUpdateGameWithoutCategoriesWhenCategoryIdsAreNull() {
        Game game = new Game();
        game.setId(2L);
        GameUpdateRequest request = new GameUpdateRequest();
        request.setTitle("Updated title");

        GameFullResponse response = new GameFullResponse();
        response.setId(2L);

        when(gameRepository.findByIdWithDetails(2L)).thenReturn(Optional.of(game));
        when(gameMapper.toFullResponse(game)).thenReturn(response);

        GameFullResponse result = gameService.updateGame(2L, request);

        assertEquals(2L, result.getId());
        verify(gameMapper).updateEntity(game, request);
    }

    @Test
    void shouldThrowWhenUpdatingMissingGame() {
        when(gameRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class,
                () -> gameService.updateGame(999L, new GameUpdateRequest()));
    }

    @Test
    void shouldThrowWhenUpdatingGameWithMissingCategory() {
        Game game = new Game();
        game.setId(3L);
        game.setCategories(new HashSet<>());

        GameUpdateRequest request = new GameUpdateRequest();
        request.setCategoryIds(List.of(123L));

        when(gameRepository.findByIdWithDetails(3L)).thenReturn(Optional.of(game));
        when(categoryRepository.findAllById(any())).thenReturn(List.of());

        assertThrows(CategoryNotFoundException.class,
                () -> gameService.updateGame(3L, request));
    }

    @Test
    void shouldDeleteUnpurchasedGameAndRemoveCartAndCategoryLinks() {
        when(gameRepository.existsById(1L)).thenReturn(true);
        when(gameRepository.isOwnedByAnyUser(1L)).thenReturn(false);
        when(orderRepository.existsNonCancelledOrderForGame(1L)).thenReturn(false);

        gameService.deleteGame(1L);

        verify(cartRepository).deleteAllByGameId(1L);
        verify(gameRepository).deleteCategoryLinksByGameId(1L);
        verify(gameRepository).deleteById(1L);
    }

    @Test
    void shouldRejectDeletingGameOwnedByUsersOrInActiveOrder() {
        when(gameRepository.existsById(1L)).thenReturn(true);
        when(gameRepository.isOwnedByAnyUser(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> gameService.deleteGame(1L));
    }

    @Test
    void shouldThrowWhenDeletingMissingGame() {
        when(gameRepository.existsById(404L)).thenReturn(false);

        assertThrows(GameNotFoundException.class,
                () -> gameService.deleteGame(404L));
    }
}
