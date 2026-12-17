package uz.miramarket.miramarket.catalog.category.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.miramarket.catalog.category.dto.CategoryResponse;
import uz.miramarket.miramarket.catalog.category.service.CategoryService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping("/api/games/{slug}/categories")
    public List<CategoryResponse> getByGame(@PathVariable("slug") String gameSlug) {
        return categoryService.getByGame(gameSlug);
    }

}