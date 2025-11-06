package com.infinum.technical.marketplace.controller;

import com.infinum.technical.marketplace.controller.dto.CategoryRequest;
import com.infinum.technical.marketplace.controller.dto.CategoryResponse;
import com.infinum.technical.marketplace.controller.dto.CategoryStatusRequest;
import com.infinum.technical.marketplace.controller.dto.PageResponse;
import com.infinum.technical.marketplace.model.CategoryStatus;
import com.infinum.technical.marketplace.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        CategoryResponse response = categoryService.addCategory(request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest().path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAllCategories(
            @RequestParam(defaultValue = "name", required = false) String sortBy,
            @RequestParam(defaultValue = "asc", required = false) String order
    ) {
        return ResponseEntity.ok(categoryService.getAllCategories(sortBy, order));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable UUID id,
            @Valid @RequestBody CategoryRequest request
    ) {
        return ResponseEntity.ok(categoryService.updateCategory(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CategoryResponse> updateCategoryStatus(
            @PathVariable UUID id,
            @RequestBody CategoryStatusRequest request
    ) {
        return ResponseEntity.ok(categoryService.updateCategoryStatus(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<CategoryResponse>> searchFilterCategories(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) CategoryStatus status,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        Page<CategoryResponse> categories = categoryService.searchFilterCategories(name, status, pageable);
        return ResponseEntity.ok(PageResponse.of(categories));
    }
}
