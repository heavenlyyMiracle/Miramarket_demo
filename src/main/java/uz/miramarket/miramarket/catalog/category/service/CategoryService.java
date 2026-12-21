package uz.miramarket.miramarket.catalog.category.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.miramarket.catalog.category.dto.CategoryCreateRequest;
import uz.miramarket.miramarket.catalog.category.dto.CategoryResponse;
import uz.miramarket.miramarket.catalog.category.dto.CategoryUpdateRequest;
import uz.miramarket.miramarket.catalog.category.entity.Category;
import uz.miramarket.miramarket.catalog.category.repository.CategoryRepository;
import uz.miramarket.miramarket.catalog.game.entity.Game;
import uz.miramarket.miramarket.catalog.game.repository.GameRepository;
import uz.miramarket.miramarket.common.exception.exceptions.CategoryNotFoundException;
import uz.miramarket.miramarket.common.exception.exceptions.GameNotFoundException;
import uz.miramarket.miramarket.common.exception.exceptions.SlugAlreadyTakenException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final GameRepository gameRepository;

    public List<CategoryResponse> getByGame(String gameSlug) {
        return categoryRepository
                .findByGameSlugAndGameActiveTrueAndActiveTrueOrderBySortOrder(gameSlug)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    @CacheEvict(cacheNames = "cacheCategory",  allEntries = true)
    public CategoryResponse create(CategoryCreateRequest request) {
        Game game = gameRepository.findById(request.gameId())
                .orElseThrow(() -> new GameNotFoundException("GAME_NOT_FOUND"));

        if (categoryRepository.existsByGameIdAndSlug(game.getId(), request.slug())) {
            throw new SlugAlreadyTakenException("SLUG_TAKEN");
        }

        Category category = Category.builder()
                .game(game)
                .name(request.name())
                .slug(request.slug())
                .sortOrder(request.sortOrder())
                .build();
        return toResponse(categoryRepository.save(category));
    }

    private CategoryResponse toResponse(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSlug());
    }

    @Transactional
    @CacheEvict(cacheNames = "cacheCategory",  allEntries = true)
    public void delete(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("CATEGORY_NOT_FOUND"));
        category.setActive(false);
    }

    @Transactional
    @CacheEvict(cacheNames = "cacheCategory",  allEntries = true)
    public void update(Long categoryId, CategoryUpdateRequest request) {

        Optional<Category> optional = categoryRepository.findById(categoryId);

        optional.ifPresent(category -> {
            category.setName(request.name());
            category.setSortOrder(request.sortOrder());
        });

    }

}
