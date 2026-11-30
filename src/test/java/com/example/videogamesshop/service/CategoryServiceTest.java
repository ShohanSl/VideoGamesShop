package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void shouldReturnAllCategories() {
        Category category = new Category();
        category.setId(1L);
        CategoryDto dto = new CategoryDto();
        dto.setId(1L);
        dto.setName("RPG");
        when(categoryRepository.findAll()).thenReturn(List.of(category));
        when(categoryMapper.toCategoryDto(category)).thenReturn(dto);

        List<CategoryDto> result = categoryService.getAllCategories();

        assertEquals(1, result.size());
        assertEquals("RPG", result.get(0).getName());
    }

    @Test
    void shouldReturnCategoryById() {
        Category category = new Category();
        category.setId(2L);
        CategoryDto dto = new CategoryDto();
        dto.setId(2L);
        dto.setName("Action");
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(categoryMapper.toCategoryDto(category)).thenReturn(dto);

        CategoryDto result = categoryService.getCategoryById(2L);

        assertEquals(2L, result.getId());
        assertEquals("Action", result.getName());
    }

    @Test
    void shouldCreateCategory() {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("Adventure");
        Category mapped = new Category();
        Category saved = new Category();
        saved.setId(10L);
        saved.setName("Adventure");
        CategoryDto dto = new CategoryDto();
        dto.setId(10L);
        dto.setName("Adventure");

        when(categoryRepository.existsByNameIgnoreCase("Adventure")).thenReturn(false);
        when(categoryMapper.toEntity(request)).thenReturn(mapped);
        when(categoryRepository.save(mapped)).thenReturn(saved);
        when(categoryMapper.toCategoryDto(saved)).thenReturn(dto);

        CategoryDto result = categoryService.createCategory(request);

        assertEquals(10L, result.getId());
        assertEquals("Adventure", result.getName());
    }

    @Test
    void shouldRejectDuplicateCategoryOnCreate() {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("RPG");
        when(categoryRepository.existsByNameIgnoreCase("RPG")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> categoryService.createCategory(request));
    }

    @Test
    void shouldUpdateCategory() {
        Category category = new Category();
        category.setId(3L);
        category.setName("Old");
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("New");
        CategoryDto dto = new CategoryDto();
        dto.setId(3L);
        dto.setName("New");

        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCase("New")).thenReturn(false);
        when(categoryMapper.toCategoryDto(category)).thenReturn(dto);

        CategoryDto result = categoryService.updateCategory(3L, request);

        assertEquals("New", result.getName());
    }

    @Test
    void shouldDeleteUnusedCategory() {
        Category category = new Category();
        category.setId(5L);
        category.setName("Strategy");
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(gameRepository.existsByCategoriesId(5L)).thenReturn(false);

        categoryService.deleteCategory(5L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void shouldRejectDeletingCategoryWithAssignedGames() {
        Category category = new Category();
        category.setId(5L);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(gameRepository.existsByCategoriesId(5L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> categoryService.deleteCategory(5L));
    }

    @Test
    void shouldThrowWhenCategoryNotFound() {
        when(categoryRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class,
                () -> categoryService.getCategoryById(100L));
    }

    @Test
    void shouldThrowWhenUpdatingMissingCategory() {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("Missing");
        when(categoryRepository.findById(101L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class,
                () -> categoryService.updateCategory(101L, request));
    }

    @Test
    void shouldThrowWhenDeletingMissingCategory() {
        when(categoryRepository.findById(102L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class,
                () -> categoryService.deleteCategory(102L));
    }
}
