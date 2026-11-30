package com.example.videogamesshop.service;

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
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GameService {

    private final GameRepository gameRepository;
    private final DeveloperRepository developerRepository;
    private final CategoryRepository categoryRepository;
    private final PublisherRepository publisherRepository;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final GameMapper gameMapper;

    @Cacheable(
            cacheNames = "gameCatalog",
            key = "T(com.example.videogamesshop.cache.GameQueryKey)"
                    + ".of(#categoryIds, #excludedGameIds, #publisherId, #title, #pageable)"
    )
    public Page<GameCatalogResponse> getCatalog(List<Long> categoryIds,
                                                List<Long> excludedGameIds,
                                                Long publisherId,
                                                String title,
                                                Pageable pageable) {
        boolean hasCategoryFilter = categoryIds != null && !categoryIds.isEmpty();
        boolean hasExclusionFilter = excludedGameIds != null && !excludedGameIds.isEmpty();
        boolean hasPublisherFilter = publisherId != null;
        boolean hasTitleFilter = title != null && !title.isBlank();

        if (!hasPublisherFilter && !hasTitleFilter && !hasExclusionFilter) {
            Page<Game> page = hasCategoryFilter
                    ? gameRepository.findByCategoriesWithDetails(categoryIds, pageable)
                    : gameRepository.findAllWithDetails(pageable);
            return page.map(gameMapper::toCatalogResponse);
        }

        return gameRepository
                .findByFiltersWithDetails(categoryIds, excludedGameIds, publisherId, title, pageable)
                .map(gameMapper::toCatalogResponse);
    }

    public GameFullResponse getGameById(Long id) {
        return gameRepository.findByIdWithDetails(id)
                .map(gameMapper::toFullResponse)
                .orElseThrow(() -> new GameNotFoundException(id));
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public GameFullResponse createGame(GameRequest request) {
        Developer developer = developerRepository.findById(request.getDeveloperId())
                .orElseThrow(() -> new DeveloperNotFoundException(
                        "developerId", request.getDeveloperId()));
        Publisher publisher = publisherRepository.findById(request.getPublisherId())
                .orElseThrow(() -> new PublisherNotFoundException(
                        "publisherId", request.getPublisherId()));

        Set<Category> categories = resolveCategories(request.getCategoryIds());

        Game game = gameMapper.toEntity(request);
        game.setTitle(request.getTitle().trim());
        game.setDeveloper(developer);
        game.setPublisher(publisher);
        game.setCategories(categories);

        Game savedGame = gameRepository.save(game);
        return gameMapper.toFullResponse(savedGame);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public GameFullResponse updateGame(Long id, GameUpdateRequest request) {
        Game existingGame = gameRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new GameNotFoundException(id));

        if (request.getDeveloperId() != null) {
            Developer developer = developerRepository.findById(request.getDeveloperId())
                    .orElseThrow(() -> new DeveloperNotFoundException(
                            "developerId", request.getDeveloperId()));
            existingGame.setDeveloper(developer);
        }
        if (request.getPublisherId() != null) {
            Publisher publisher = publisherRepository.findById(request.getPublisherId())
                    .orElseThrow(() -> new PublisherNotFoundException(
                            "publisherId", request.getPublisherId()));
            existingGame.setPublisher(publisher);
        }
        if (request.getCategoryIds() != null) {
            if (existingGame.getCategories() != null) {
                existingGame.getCategories().forEach(cat -> cat.getGames().remove(existingGame));
            }
            Set<Category> newCategories = resolveCategories(request.getCategoryIds());
            existingGame.setCategories(newCategories);
            newCategories.forEach(cat -> cat.getGames().add(existingGame));
        }

        gameMapper.updateEntity(existingGame, request);
        if (request.getTitle() != null) {
            existingGame.setTitle(request.getTitle().trim());
        }
        return gameMapper.toFullResponse(existingGame);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public void deleteGame(Long id) {
        if (!gameRepository.existsById(id)) {
            throw new GameNotFoundException(id);
        }
        if (gameRepository.isOwnedByAnyUser(id)
                || orderRepository.existsNonCancelledOrderForGame(id)) {
            throw new ConflictException(
                    "Cannot delete game that is owned by users or present in active/paid orders");
        }

        cartRepository.deleteAllByGameId(id);
        gameRepository.deleteCategoryLinksByGameId(id);
        gameRepository.deleteById(id);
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
}
