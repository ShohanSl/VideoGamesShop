package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.dto.developer.DeveloperBulkGameRequest;
import com.example.videogamesshop.dto.developer.DeveloperCatalogResponse;
import com.example.videogamesshop.dto.developer.DeveloperCreateRequest;
import com.example.videogamesshop.dto.developer.DeveloperFullResponse;
import com.example.videogamesshop.dto.developer.DeveloperUpdateRequest;
import com.example.videogamesshop.dto.developer.DeveloperWithGamesResponse;
import com.example.videogamesshop.dto.game.GameFullResponse;
import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.entity.Developer;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.exception.CategoryNotFoundException;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.DeveloperNotFoundException;
import com.example.videogamesshop.exception.DuplicateResourceException;
import com.example.videogamesshop.exception.PublisherNotFoundException;
import com.example.videogamesshop.mapper.DeveloperMapper;
import com.example.videogamesshop.mapper.GameMapper;
import com.example.videogamesshop.repository.CategoryRepository;
import com.example.videogamesshop.repository.DeveloperRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.PublisherRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PublisherRepository publisherRepository;

    @Mock
    private DeveloperMapper developerMapper;

    @Mock
    private GameMapper gameMapper;

    @InjectMocks
    private DeveloperService developerService;

    @Test
    void shouldReturnAllDevelopers() {
        Developer developer = new Developer();
        developer.setId(1L);
        DeveloperCatalogResponse response = new DeveloperCatalogResponse();
        response.setId(1L);
        response.setName("Valve");
        when(developerRepository.findAll()).thenReturn(List.of(developer));
        when(developerMapper.toCatalogResponse(developer)).thenReturn(response);

        List<DeveloperCatalogResponse> result = developerService.getAllDevelopers();

        assertEquals(1, result.size());
        assertEquals("Valve", result.get(0).getName());
    }

    @Test
    void shouldReturnDeveloperById() {
        Developer developer = new Developer();
        developer.setId(2L);
        DeveloperFullResponse response = new DeveloperFullResponse();
        response.setId(2L);
        when(developerRepository.findById(2L)).thenReturn(Optional.of(developer));
        when(developerMapper.toFullResponse(developer)).thenReturn(response);

        DeveloperFullResponse result = developerService.getDeveloperById(2L);

        assertEquals(2L, result.getId());
    }

    @Test
    void shouldThrowWhenDeveloperMissingById() {
        when(developerRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(DeveloperNotFoundException.class,
                () -> developerService.getDeveloperById(9L));
    }

    @Test
    void shouldCreateDeveloper() {
        DeveloperCreateRequest request = new DeveloperCreateRequest();
        request.setName("BioWare");
        request.setCountry("Canada");
        request.setFoundedDate(LocalDate.of(1995, 2, 1));
        Developer mapped = new Developer();
        Developer saved = new Developer();
        saved.setId(3L);
        DeveloperFullResponse response = new DeveloperFullResponse();
        response.setId(3L);
        response.setName("BioWare");
        when(developerRepository.existsByNameIgnoreCase("BioWare")).thenReturn(false);
        when(developerMapper.toEntity(request)).thenReturn(mapped);
        when(developerRepository.save(mapped)).thenReturn(saved);
        when(developerMapper.toFullResponse(saved)).thenReturn(response);

        DeveloperFullResponse result = developerService.createDeveloper(request);

        assertEquals(3L, result.getId());
        assertEquals("BioWare", result.getName());
    }

    @Test
    void shouldRejectDuplicateDeveloperOnCreate() {
        DeveloperCreateRequest request = new DeveloperCreateRequest();
        request.setName("Valve");
        when(developerRepository.existsByNameIgnoreCase("Valve")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> developerService.createDeveloper(request));
    }

    @Test
    void shouldUpdateDeveloper() {
        Developer developer = new Developer();
        developer.setId(4L);
        developer.setName("Old Dev");
        DeveloperUpdateRequest request = new DeveloperUpdateRequest();
        request.setName("Updated Dev");
        DeveloperFullResponse response = new DeveloperFullResponse();
        response.setId(4L);
        response.setName("Updated Dev");
        when(developerRepository.findById(4L)).thenReturn(Optional.of(developer));
        when(developerRepository.existsByNameIgnoreCase("Updated Dev")).thenReturn(false);
        when(developerMapper.toFullResponse(developer)).thenReturn(response);

        DeveloperFullResponse result = developerService.updateDeveloper(4L, request);

        assertEquals("Updated Dev", developer.getName());
        assertEquals("Updated Dev", result.getName());
    }

    @Test
    void shouldThrowWhenUpdatingMissingDeveloper() {
        DeveloperUpdateRequest request = new DeveloperUpdateRequest();
        request.setName("Ghost");
        when(developerRepository.findById(44L)).thenReturn(Optional.empty());

        assertThrows(DeveloperNotFoundException.class,
                () -> developerService.updateDeveloper(44L, request));
    }

    @Test
    void shouldDeleteDeveloperWithoutGames() {
        Developer developer = new Developer();
        developer.setId(11L);
        when(developerRepository.findById(11L)).thenReturn(Optional.of(developer));
        when(gameRepository.existsByDeveloperId(11L)).thenReturn(false);

        developerService.deleteDeveloper(11L);

        verify(developerRepository).delete(developer);
    }

    @Test
    void shouldRejectDeletingDeveloperWithAssignedGames() {
        Developer developer = new Developer();
        developer.setId(11L);
        when(developerRepository.findById(11L)).thenReturn(Optional.of(developer));
        when(gameRepository.existsByDeveloperId(11L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> developerService.deleteDeveloper(11L));
    }

    @Test
    void shouldThrowWhenDeletingMissingDeveloper() {
        when(developerRepository.findById(6L)).thenReturn(Optional.empty());

        assertThrows(DeveloperNotFoundException.class,
                () -> developerService.deleteDeveloper(6L));
    }

    @Test
    void shouldCreateDeveloperWithGames() {
        DeveloperCreateRequest developerRequest = new DeveloperCreateRequest();
        developerRequest.setName("CD Projekt Red");
        developerRequest.setCountry("Poland");
        developerRequest.setFoundedDate(LocalDate.of(1994, 5, 1));

        DeveloperBulkGameRequest gameRequest = new DeveloperBulkGameRequest();
        gameRequest.setTitle("The Witcher 3");
        gameRequest.setPrice(new BigDecimal("49.99"));
        gameRequest.setReleaseDate(LocalDate.of(2015, 5, 19));
        gameRequest.setDescription("RPG");
        gameRequest.setPublisherId(2L);
        gameRequest.setCategoryIds(List.of(3L));

        Developer mappedDeveloper = new Developer();
        Developer savedDeveloper = new Developer();
        savedDeveloper.setId(1L);
        savedDeveloper.setName("CD Projekt Red");

        Publisher publisher = new Publisher();
        publisher.setId(2L);
        Category category = new Category();
        category.setId(3L);

        GameFullResponse gameResponse = new GameFullResponse();
        gameResponse.setId(10L);
        gameResponse.setTitle("The Witcher 3");
        DeveloperFullResponse developerResponse = new DeveloperFullResponse();
        developerResponse.setId(1L);
        developerResponse.setName("CD Projekt Red");

        when(developerRepository.existsByNameIgnoreCase("CD Projekt Red")).thenReturn(false);
        when(developerMapper.toEntity(developerRequest)).thenReturn(mappedDeveloper);
        when(developerRepository.save(mappedDeveloper)).thenReturn(savedDeveloper);
        when(publisherRepository.findById(2L)).thenReturn(Optional.of(publisher));
        when(categoryRepository.findAllById(any())).thenReturn(List.of(category));
        when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(gameMapper.toFullResponse(any(Game.class))).thenReturn(gameResponse);
        when(developerMapper.toFullResponse(savedDeveloper)).thenReturn(developerResponse);

        DeveloperWithGamesResponse result = developerService.createDeveloperWithGames(
                developerRequest, List.of(gameRequest));

        assertSame(developerResponse, result.getDeveloper());
        assertEquals(1, result.getCreatedGamesCount());
        assertEquals("The Witcher 3", result.getGames().get(0).getTitle());
        verify(gameRepository).save(any(Game.class));
    }

    @Test
    void shouldThrowWhenPublisherMissingInBulkOperation() {
        DeveloperCreateRequest developerRequest = new DeveloperCreateRequest();
        developerRequest.setName("Tx Studio");
        developerRequest.setCountry("Poland");
        developerRequest.setFoundedDate(LocalDate.of(2020, 1, 10));

        DeveloperBulkGameRequest gameRequest = new DeveloperBulkGameRequest();
        gameRequest.setTitle("Broken Game");
        gameRequest.setPrice(new BigDecimal("39.99"));
        gameRequest.setReleaseDate(LocalDate.of(2024, 2, 1));
        gameRequest.setDescription("This one should fail");
        gameRequest.setPublisherId(999L);
        gameRequest.setCategoryIds(List.of(1L));

        Developer mappedDeveloper = new Developer();
        Developer savedDeveloper = new Developer();
        savedDeveloper.setId(101L);

        when(developerRepository.existsByNameIgnoreCase("Tx Studio")).thenReturn(false);
        when(developerMapper.toEntity(developerRequest)).thenReturn(mappedDeveloper);
        when(developerRepository.save(mappedDeveloper)).thenReturn(savedDeveloper);
        when(publisherRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PublisherNotFoundException.class,
                () -> developerService.createDeveloperWithGames(
                        developerRequest, List.of(gameRequest)));
    }

    @Test
    void shouldThrowWhenCategoryMissingInBulkOperation() {
        DeveloperCreateRequest developerRequest = new DeveloperCreateRequest();
        developerRequest.setName("Valve");
        developerRequest.setCountry("USA");
        developerRequest.setFoundedDate(LocalDate.of(1996, 8, 24));

        DeveloperBulkGameRequest gameRequest = new DeveloperBulkGameRequest();
        gameRequest.setTitle("Portal");
        gameRequest.setPrice(new BigDecimal("9.99"));
        gameRequest.setReleaseDate(LocalDate.of(2007, 10, 10));
        gameRequest.setDescription("Puzzle");
        gameRequest.setPublisherId(2L);
        gameRequest.setCategoryIds(List.of(404L));

        Developer mappedDeveloper = new Developer();
        Developer savedDeveloper = new Developer();
        savedDeveloper.setId(1L);
        Publisher publisher = new Publisher();
        publisher.setId(2L);

        when(developerRepository.existsByNameIgnoreCase("Valve")).thenReturn(false);
        when(developerMapper.toEntity(developerRequest)).thenReturn(mappedDeveloper);
        when(developerRepository.save(mappedDeveloper)).thenReturn(savedDeveloper);
        when(publisherRepository.findById(2L)).thenReturn(Optional.of(publisher));
        when(categoryRepository.findAllById(any())).thenReturn(List.of());

        assertThrows(CategoryNotFoundException.class,
                () -> developerService.createDeveloperWithGames(
                        developerRequest, List.of(gameRequest)));
    }
}
