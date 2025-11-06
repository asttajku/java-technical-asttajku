package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.CategoryRequest;
import com.infinum.technical.marketplace.controller.dto.CategoryRequestFixtures;
import com.infinum.technical.marketplace.controller.dto.CategoryResponse;
import com.infinum.technical.marketplace.controller.dto.CategoryStatusRequest;
import com.infinum.technical.marketplace.exception.CategoryExistsException;
import com.infinum.technical.marketplace.model.Category;
import com.infinum.technical.marketplace.model.CategoryFixtures;
import com.infinum.technical.marketplace.model.CategoryStatus;
import com.infinum.technical.marketplace.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void addCategory_ValidArguments_ShouldAddCategory() {
        // Given
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();
        given(categoryRepository.findByName(req.name()))
                .willReturn(Optional.empty());
        given(categoryRepository.save(any(Category.class)))
                .willReturn(CategoryFixtures.generateElectronicsCategory());

        // When
        CategoryResponse response = categoryService.addCategory(req);

        // Then
        then(categoryRepository).should().save(any(Category.class));

        assertThat(response.name()).isEqualTo(req.name());
    }

    @Test
    void addCategory_DuplicateName_CategoryExistsException() {
        // Given
        CategoryRequest req = CategoryRequestFixtures.generateInvalidCategoryRequest();
        given(categoryRepository.findByName(req.name()))
                .willReturn(Optional.of(new Category(req.name())));

        // When
        try {
            categoryService.addCategory(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(CategoryExistsException.class);
        }

        // Then
        then(categoryRepository).should().findByName(req.name());
        then(categoryRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void getAllCategories_ValidArguments_ShouldReturnSortedCategories() {
        // Given
        Category category1 = CategoryFixtures.generateBooksCategory(); // Books
        Category category2 = CategoryFixtures.generateElectronicsCategory(); // Electronics
        given(categoryRepository.findAll(any(Sort.class))).willReturn(List.of(category1, category2));

        // When
        List<CategoryResponse> result = categoryService.getAllCategories("name", "asc");

        // Then
        ArgumentCaptor<Sort> captor = ArgumentCaptor.forClass(Sort.class);
        then(categoryRepository).should().findAll(captor.capture());
        Sort.Order order = captor.getValue().getOrderFor("name");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);

        assertThat(result.getFirst().name()).isEqualTo("Books");
        assertThat(result.getLast().name()).isEqualTo("Electronics");
    }

    @Test
    void updateCategory_ValidArguments_ShouldUpdateCategory() {
        // Given
        UUID categoryId = UUID.randomUUID();
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();
        Category existingCategory = CategoryFixtures.generateElectronicsCategory();
        existingCategory.setId(categoryId);
        existingCategory.setName("Old name");

        given(categoryRepository.findById(existingCategory.getId()))
                .willReturn(Optional.of(existingCategory));
        given(categoryRepository.findByName(req.name()))
                .willReturn(Optional.empty());

        // When
        CategoryResponse response = categoryService.updateCategory(categoryId, req);

        // Then
        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        then(categoryRepository).should().findById(categoryId);
        then(categoryRepository).should().findByName(req.name());
        then(categoryRepository).should().save(captor.capture());

        Category savedCategory = captor.getValue();
        assertThat(savedCategory.getName()).isEqualTo(req.name());
        assertThat(savedCategory.getId()).isEqualTo(categoryId);
        assertThat(response.name()).isEqualTo(req.name());
    }

    @Test
    void updateCategory_CategoryNotFound_ThrowsIllegalArgumentException() {
        // Given
        UUID categoryId = UUID.randomUUID();
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        given(categoryRepository.findById(categoryId))
                .willReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> categoryService.updateCategory(categoryId, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Category with id " + categoryId + " not found");

        then(categoryRepository).should().findById(categoryId);
        then(categoryRepository).should(never()).findByName(any());
        then(categoryRepository).should(never()).save(any());
    }

    @Test
    void updateCategory_DuplicateName_ThrowsCategoryExistsException() {
        // Given
        UUID categoryId = UUID.randomUUID();
        UUID otherCategoryId = UUID.randomUUID();
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        Category existingCategory = CategoryFixtures.generateElectronicsCategory();
        existingCategory.setId(categoryId);
        existingCategory.setName("OldName");

        Category otherCategory = CategoryFixtures.generateBooksCategory();
        otherCategory.setId(otherCategoryId);
        otherCategory.setName(req.name());

        given(categoryRepository.findById(categoryId))
                .willReturn(Optional.of(existingCategory));
        given(categoryRepository.findByName(req.name()))
                .willReturn(Optional.of(otherCategory));

        // When / Then
        assertThatThrownBy(() -> categoryService.updateCategory(categoryId, req))
                .isInstanceOf(CategoryExistsException.class)
                .hasMessageContaining("Category with name " + req.name() + " already exists");

        then(categoryRepository).should().findById(categoryId);
        then(categoryRepository).should().findByName(req.name());
        then(categoryRepository).should(never()).save(any());
    }

    @Test
    void updateCategoryStatus_ActiveCategory_ShouldDeactivateCategory() {
        // Given
        UUID categoryId = UUID.randomUUID();
        Category activeCategory = CategoryFixtures.generateElectronicsCategory();
        CategoryStatusRequest request = CategoryRequestFixtures.generateDeactivateStatusRequest();
        activeCategory.setId(categoryId);
        activeCategory.setStatus(CategoryStatus.ACTIVE);

        given(categoryRepository.findById(categoryId))
                .willReturn(Optional.of(activeCategory));

        // When
        CategoryResponse response = categoryService.updateCategoryStatus(categoryId, request);

        // Then
        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        then(categoryRepository).should().findById(categoryId);
        then(categoryRepository).should().save(captor.capture());

        Category savedCategory = captor.getValue();
        assertThat(savedCategory.getStatus()).isEqualTo(CategoryStatus.INACTIVE);
        assertThat(response.status()).isEqualTo("INACTIVE");
    }

    @Test
    void updateCategoryStatus_CategoryNotFound_ThrowsIllegalArgumentException() {
        // Given
        UUID categoryId = UUID.randomUUID();
        CategoryStatusRequest request = CategoryRequestFixtures.generateActivateStatusRequest();
        given(categoryRepository.findById(categoryId))
                .willReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> categoryService.updateCategoryStatus(categoryId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Category with id " + categoryId + " not found");

        then(categoryRepository).should().findById(categoryId);
        then(categoryRepository).should(never()).save(any());
    }

    @Test
    void updateCategoryStatus_InactiveCategory_ShouldReactivateCategory() {
        // Given
        UUID categoryId = UUID.randomUUID();
        Category inactiveCategory = CategoryFixtures.generateElectronicsCategory();
        CategoryStatusRequest request = CategoryRequestFixtures.generateActivateStatusRequest();
        inactiveCategory.setId(categoryId);
        inactiveCategory.setStatus(CategoryStatus.INACTIVE);

        given(categoryRepository.findById(categoryId))
                .willReturn(Optional.of(inactiveCategory));

        // When
        CategoryResponse response = categoryService.updateCategoryStatus(categoryId, request);

        // Then
        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        then(categoryRepository).should().findById(categoryId);
        then(categoryRepository).should().save(captor.capture());

        Category savedCategory = captor.getValue();
        assertThat(savedCategory.getStatus()).isEqualTo(CategoryStatus.ACTIVE);
        assertThat(response.status()).isEqualTo("ACTIVE");
    }

    @Test
    void searchFilterCategories_NoFilters_ShouldReturnAllCategories() {
        // Given
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        List<Category> categories = List.of(category1, category2);

        Pageable pageable = PageRequest.of(0, 20, Sort.by("name").ascending());
        Page<Category> categoryPage = new PageImpl<>(categories, pageable, categories.size());

        given(categoryRepository.findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class)))
                .willReturn(categoryPage);

        // When
        Page<CategoryResponse> result = categoryService.searchFilterCategories(null, null, pageable);

        // Then
        then(categoryRepository).should().findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class));
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void searchFilterCategories_FilterByName_ShouldReturnMatchingCategories() {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Category> categories = List.of(category);

        Pageable pageable = PageRequest.of(0, 20, Sort.by("name").ascending());
        Page<Category> categoryPage = new PageImpl<>(categories, pageable, categories.size());

        given(categoryRepository.findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class)))
                .willReturn(categoryPage);

        // When
        Page<CategoryResponse> result = categoryService.searchFilterCategories("electron", null, pageable);

        // Then
        then(categoryRepository).should().findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class));
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().name()).contains("Electronics");
    }

    @Test
    void searchFilterCategories_FilterByStatus_ShouldReturnMatchingCategories() {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Category> categories = List.of(category);

        Pageable pageable = PageRequest.of(0, 20, Sort.by("name").ascending());
        Page<Category> categoryPage = new PageImpl<>(categories, pageable, categories.size());

        given(categoryRepository.findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class)))
                .willReturn(categoryPage);

        // When
        Page<CategoryResponse> result = categoryService.searchFilterCategories(null, com.infinum.technical.marketplace.model.CategoryStatus.ACTIVE, pageable);

        // Then
        then(categoryRepository).should().findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class));
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().status()).isEqualTo("ACTIVE");
    }

    @Test
    void searchFilterCategories_FilterByNameAndStatus_ShouldReturnMatchingCategories() {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Category> categories = List.of(category);

        Pageable pageable = PageRequest.of(0, 20, Sort.by("name").ascending());
        Page<Category> categoryPage = new PageImpl<>(categories, pageable, categories.size());

        given(categoryRepository.findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class)))
                .willReturn(categoryPage);

        // When
        Page<CategoryResponse> result = categoryService.searchFilterCategories("electron", com.infinum.technical.marketplace.model.CategoryStatus.ACTIVE, pageable);

        // Then
        then(categoryRepository).should().findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class));
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().name()).contains("Electronics");
        assertThat(result.getContent().getFirst().status()).isEqualTo("ACTIVE");
    }

    @Test
    void searchFilterCategories_NoMatchingCategories_ShouldReturnEmptyPage() {
        // Given
        List<Category> categories = List.of();

        Pageable pageable = PageRequest.of(0, 20, Sort.by("name").ascending());
        Page<Category> categoryPage = new PageImpl<>(categories, pageable, 0);

        given(categoryRepository.findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class)))
                .willReturn(categoryPage);

        // When
        Page<CategoryResponse> result = categoryService.searchFilterCategories("nonexistent", CategoryStatus.INACTIVE, pageable);

        // Then
        then(categoryRepository).should().findAll(ArgumentMatchers.<Specification<Category>>any(), any(Pageable.class));
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    void getAllCategories_PageSizeExceedsLimit_ShouldThrowIllegalArgumentException() {
        // Given
        Pageable pageable = PageRequest.of(0, 101, Sort.by("name").ascending());

        // When
        assertThatThrownBy(() -> categoryService.searchFilterCategories(null, null, pageable))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Page size exceeds the maximum limit of 100");

        // Then
        then(categoryRepository).should(never()).findAll(any(Sort.class));
    }
}
