package uz.miramarket.miramarket.catalog.category.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.catalog.category.dto.CategoryRequest;
import uz.miramarket.miramarket.catalog.category.dto.CategoryResponse;
import uz.miramarket.miramarket.catalog.category.service.CategoryService;

@RestController
@RequestMapping("/api/admin/category")
public class AdminCategoryController {


    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping("/create")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest categoryRequest){

        CategoryResponse categoryResponse = categoryService.create(categoryRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(categoryResponse);
    }






}
