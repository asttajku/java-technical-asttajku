package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.CategoryRequest;
import com.infinum.technical.marketplace.controller.dto.CategoryResponse;
import com.infinum.technical.marketplace.controller.dto.CategoryStatusRequest;
import com.infinum.technical.marketplace.exception.CategoryExistsException;
import com.infinum.technical.marketplace.model.Category;
import com.infinum.technical.marketplace.model.CategoryStatus;
import com.infinum.technical.marketplace.repository.CategoryRepository;
import com.infinum.technical.marketplace.service.specification.CategorySpecification;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CategoryService {
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "createdAt");
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public CategoryResponse addCategory(CategoryRequest request) {
        if (categoryRepository.findByName(request.name()).isPresent()) {
            throw new CategoryExistsException("Category with name " + request.name() + " already exists");
        }
        return new CategoryResponse(categoryRepository.save(new Category(request.name())));
    }

    public List<CategoryResponse> getAllCategories(String sortBy, String order) {
        Sort sort = getSort(sortBy, order);

        return categoryRepository.findAll(sort)
                .stream().map(CategoryResponse::new).toList();
    }

    private static Sort getSort(String sortBy, String order) {
        Set<String> allowedFields = Set.of("name", "createdAt");

        if (!allowedFields.contains(sortBy)) {
            sortBy = "name";
        }

        Sort.Direction direction = order.equalsIgnoreCase("asc")
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(direction, sortBy);
    }

    public CategoryResponse updateCategory(UUID id, @Valid CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category with id " + id + " not found"));

        if (categoryRepository.findByName(request.name())
                .filter(existingCategory -> !existingCategory.getId().equals(id))
                .isPresent()) {
            throw new CategoryExistsException("Category with name " + request.name() + " already exists");
        }

        category.setName(request.name());
        categoryRepository.save(category);
        return new CategoryResponse(category);
    }

    public CategoryResponse updateCategoryStatus(UUID id, @Valid CategoryStatusRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category with id " + id + " not found"));

        category.setStatus(request.active());
        categoryRepository.save(category);
        return new CategoryResponse(category);
    }

    public Page<CategoryResponse> searchFilterCategories(String name, CategoryStatus status, Pageable pageable) {
        Specification<Category> spec = CategorySpecification.hasStatus(status)
                .and(CategorySpecification.nameContains(name));
        Pageable safePageable = sanitizePageable(pageable);
        return categoryRepository.findAll(spec, safePageable).map(CategoryResponse::new);
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Page size exceeds the maximum limit of 100");
        }

        if (pageable.getSort().isUnsorted()) {
            return PageRequest.of(
                    pageable.getPageNumber(),
                    pageable.getPageSize(),
                    Sort.by(Sort.Direction.ASC, "name")
            );
        }

        Sort sanitizedSort = Sort.unsorted();
        for (Sort.Order order : pageable.getSort()) {
            if (ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                sanitizedSort = sanitizedSort.and(Sort.by(order.getDirection(), order.getProperty()));
            }
        }

        if (sanitizedSort.isUnsorted()) {
            sanitizedSort = Sort.by(Sort.Direction.ASC, "name");
        }

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sanitizedSort);
    }
}
