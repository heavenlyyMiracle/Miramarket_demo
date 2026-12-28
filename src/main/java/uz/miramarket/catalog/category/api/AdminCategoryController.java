package uz.miramarket.catalog.category.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.catalog.category.service.CategoryService;

@RestController
@RequestMapping("/api/admin/category")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCategoryController {


    private final CategoryService categoryService;

    @PostMapping("/create")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryCreateRequest categoryRequest){

        CategoryResponse categoryResponse = categoryService.create(categoryRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(categoryResponse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryUpdateRequest request) {
        categoryService.update(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/delete/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id){

        categoryService.delete(id);

        return ResponseEntity.noContent().build();
    }
}
