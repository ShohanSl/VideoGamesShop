package com.example.videogamesshop.service;

import com.example.videogamesshop.dto.category.CategoryCreateRequest;
import com.example.videogamesshop.dto.category.CategoryDto;
import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.exception.CategoryNotFoundException;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.DuplicateResourceException;
import com.example.videogamesshop.mapper.CategoryMapper;
import com.example.videogamesshop.repository.CategoryRepository;
import com.example.videogamesshop.repository.GameRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final GameRepository gameRepository;
    private final CategoryMapper categoryMapper;

    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(categoryMapper::toCategoryDto)
                .toList();
    }

    public CategoryDto getCategoryById(Long id) {
        return categoryMapper.toCategoryDto(findCategoryById(id));
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public CategoryDto createCategory(CategoryCreateRequest request) {
        String normalizedName = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Category already exists: " + normalizedName);
        }
        Category category = categoryMapper.toEntity(request);
        category.setName(normalizedName);
        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toCategoryDto(savedCategory);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public CategoryDto updateCategory(Long id, CategoryCreateRequest request) {
        Category category = findCategoryById(id);
        String normalizedName = request.getName().trim();
        if (!normalizedName.equalsIgnoreCase(category.getName())
                && categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Category already exists: " + normalizedName);
        }
        category.setName(normalizedName);
        return categoryMapper.toCategoryDto(category);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public void deleteCategory(Long id) {
        Category category = findCategoryById(id);
        if (gameRepository.existsByCategoriesId(id)) {
            throw new ConflictException("Cannot delete category while games are assigned to it");
        }
        categoryRepository.delete(category);
    }

    private Category findCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
    }
}
