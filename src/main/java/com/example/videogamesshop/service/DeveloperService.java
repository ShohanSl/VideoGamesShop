package com.example.videogamesshop.service;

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
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeveloperService {

    private final DeveloperRepository developerRepository;
    private final GameRepository gameRepository;
    private final CategoryRepository categoryRepository;
    private final PublisherRepository publisherRepository;
    private final DeveloperMapper developerMapper;
    private final GameMapper gameMapper;

    public List<DeveloperCatalogResponse> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(developerMapper::toCatalogResponse)
                .toList();
    }

    public DeveloperFullResponse getDeveloperById(Long id) {
        return developerMapper.toFullResponse(findDeveloperById(id));
    }

    @Transactional
    public DeveloperFullResponse createDeveloper(DeveloperCreateRequest request) {
        String name = request.getName().trim();
        if (developerRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Developer already exists: " + name);
        }
        Developer developer = developerMapper.toEntity(request);
        developer.setName(name);
        Developer savedDeveloper = developerRepository.save(developer);
        return developerMapper.toFullResponse(savedDeveloper);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public DeveloperFullResponse updateDeveloper(Long id, DeveloperUpdateRequest request) {
        Developer developer = findDeveloperById(id);
        if (request.getName() != null) {
            String normalizedName = request.getName().trim();
            if (!normalizedName.equalsIgnoreCase(developer.getName())
                    && developerRepository.existsByNameIgnoreCase(normalizedName)) {
                throw new DuplicateResourceException("Developer already exists: " + normalizedName);
            }
            developer.setName(normalizedName);
        }
        if (request.getCountry() != null) {
            developer.setCountry(request.getCountry().trim());
        }
        if (request.getFoundedDate() != null) {
            developer.setFoundedDate(request.getFoundedDate());
        }
        return developerMapper.toFullResponse(developer);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public void deleteDeveloper(Long id) {
        Developer developer = findDeveloperById(id);
        if (gameRepository.existsByDeveloperId(id)) {
            throw new ConflictException("Cannot delete developer while games are assigned to it");
        }
        developerRepository.delete(developer);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public DeveloperWithGamesResponse createDeveloperWithGames(
            DeveloperCreateRequest devRequest, List<DeveloperBulkGameRequest> gameRequests) {
        String name = devRequest.getName().trim();
        if (developerRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Developer already exists: " + name);
        }
        Developer developerToSave = developerMapper.toEntity(devRequest);
        developerToSave.setName(name);
        Developer developer = developerRepository.save(developerToSave);

        List<GameFullResponse> createdGames = gameRequests.stream()
                .map(gameRequest -> createGameForDeveloper(developer, gameRequest))
                .map(gameRepository::save)
                .map(gameMapper::toFullResponse)
                .toList();

        DeveloperWithGamesResponse response = new DeveloperWithGamesResponse();
        response.setDeveloper(developerMapper.toFullResponse(developer));
        response.setGames(createdGames);
        response.setCreatedGamesCount(createdGames.size());
        return response;
    }

    private Game createGameForDeveloper(Developer developer, DeveloperBulkGameRequest request) {
        Publisher publisher = findPublisherById(request.getPublisherId());
        Set<Category> categories = resolveCategories(request.getCategoryIds());

        Game game = new Game();
        game.setTitle(request.getTitle().trim());
        game.setPrice(request.getPrice());
        game.setReleaseDate(request.getReleaseDate());
        game.setDescription(request.getDescription());
        game.setDeveloper(developer);
        game.setPublisher(publisher);
        game.setCategories(categories);

        developer.getGames().add(game);
        publisher.getGames().add(game);
        categories.forEach(category -> category.getGames().add(game));
        return game;
    }

    private Set<Category> resolveCategories(List<Long> categoryIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>(categoryIds);
        Map<Long, Category> byId = categoryRepository.findAllById(uniqueIds).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        Set<Category> categories = new HashSet<>();
        for (Long categoryId : uniqueIds) {
            Category category = byId.get(categoryId);
            if (category == null) {
                throw new CategoryNotFoundException("categoryIds", categoryId);
            }
            categories.add(category);
        }
        return categories;
    }

    private Developer findDeveloperById(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new DeveloperNotFoundException(id));
    }

    private Publisher findPublisherById(Long id) {
        return publisherRepository.findById(id)
                .orElseThrow(() -> new PublisherNotFoundException("publisherId", id));
    }
}
