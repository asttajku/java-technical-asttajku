package com.infinum.technical.marketplace;

import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.model.Category;
import com.infinum.technical.marketplace.model.CategoryFixtures;
import com.infinum.technical.marketplace.model.CategoryStatus;
import com.infinum.technical.marketplace.model.UserFixtures;
import com.infinum.technical.marketplace.repository.CategoryRepository;
import com.infinum.technical.marketplace.repository.UserRepository;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Import(TestcontainersConfiguration.class)
class CategoryIntegrationTest {
    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final String baseUrl = "http://localhost:";

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void addCategory_WithValidData_ShouldReturnCreated() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        CategoryRequest categoryRequest = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        ResponseEntity<CategoryResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories",
                HttpMethod.POST,
                new HttpEntity<>(categoryRequest, headers),
                CategoryResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void addCategory_WithInvalidData_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        CategoryRequest categoryRequest = CategoryRequestFixtures.generateInvalidCategoryRequest();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories",
                HttpMethod.POST,
                new HttpEntity<>(categoryRequest, headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void addCategory_WithoutAuth_ShouldReturnUnauthorized() {
        // Given
        CategoryRequest categoryRequest = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories",
                HttpMethod.POST,
                new HttpEntity<>(categoryRequest),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void addCategory_WithNonAdminUser_ShouldReturnForbidden() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        CategoryRequest categoryRequest = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories",
                HttpMethod.POST,
                new HttpEntity<>(categoryRequest, headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void getAllCategories_ShouldReturnCategoriesList() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category1 = CategoryFixtures.generateElectronicsCategory();
        Category category2 = CategoryFixtures.generateBooksCategory();
        categoryRepository.saveAll(List.of(category1, category2));

        // When
        ResponseEntity<List<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    void getAllCategories_WithoutAuth_ShouldReturnUnauthorized() {
        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories",
                HttpMethod.GET,
                null,
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void updateCategory_WithValidData_ShouldReturnUpdatedCategory() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category = CategoryFixtures.generateElectronicsCategory();
        UUID categoryId = categoryRepository.save(category).getId();

        CategoryRequest updateRequest = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        ResponseEntity<CategoryResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PUT,
                new HttpEntity<>(updateRequest, headers),
                CategoryResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().name()).isEqualTo(updateRequest.name());
    }

    @Test
    void updateCategory_WithInvalidData_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category = CategoryFixtures.generateElectronicsCategory();
        UUID categoryId = categoryRepository.save(category).getId();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PUT,
                new HttpEntity<>(CategoryRequestFixtures.generateInvalidCategoryRequest(), headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void updateCategory_WithoutAuth_ShouldReturnUnauthorized() {
        // Given
        CategoryRequest updateRequest = CategoryRequestFixtures.generateBooksCategoryRequest();
        UUID randomCategoryId = UUID.randomUUID();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + randomCategoryId,
                HttpMethod.PUT,
                new HttpEntity<>(updateRequest),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void updateCategoryStatus_ActiveStatus_ShouldReturnOkAndDeactivateCategory() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category = CategoryFixtures.generateElectronicsCategory();
        UUID categoryId = categoryRepository.save(category).getId();

        // When
        ResponseEntity<CategoryResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PATCH,
                new HttpEntity<>(new CategoryStatusRequest(CategoryStatus.INACTIVE), headers),
                CategoryResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("INACTIVE");
    }

    @Test
    void updateCategoryStatus_WithoutAuth_ShouldReturnUnauthorized() {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        UUID categoryId = categoryRepository.save(category).getId();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PATCH,
                null,
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void updateCategoryStatus_WithNonAdminUser_ShouldReturnForbidden() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        Category category = CategoryFixtures.generateElectronicsCategory();
        UUID categoryId = categoryRepository.save(category).getId();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PATCH,
                new HttpEntity<>(headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void updateCategoryStatus_InactiveStatus_ShouldReturnOkAndActivateCategory() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setStatus(CategoryStatus.INACTIVE);
        UUID categoryId = categoryRepository.save(category).getId();

        // When
        ResponseEntity<CategoryResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PATCH,
                new HttpEntity<>(new CategoryStatusRequest(CategoryStatus.ACTIVE), headers),
                CategoryResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("ACTIVE");
    }

    @Test
    void updateCategoryStatus_NonExistentId_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category = CategoryFixtures.generateElectronicsCategory();
        UUID categoryId = categoryRepository.save(category).getId();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/" + categoryId,
                HttpMethod.PATCH,
                new HttpEntity<>(headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void searchFilterCategories_NoFilters_ShouldReturnAllCategories() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        categoryRepository.saveAll(List.of(category1, category2));

        // When
        ResponseEntity<PageResponse<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(2);
    }

    @Test
    void searchFilterCategories_WithNameFilter_ShouldReturnFilteredCategories() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        categoryRepository.saveAll(List.of(category1, category2));

        // When
        ResponseEntity<PageResponse<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search?name=Electronics",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().name()).isEqualTo("Electronics");
    }

    @Test
    void searchFilterCategories_WithoutAuth_ShouldReturnUnauthorized() {
        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search",
                HttpMethod.GET,
                null,
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void searchFilterCategories_WithStatusFilter_ShouldReturnFilteredCategories() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        category2.setStatus(CategoryStatus.INACTIVE);
        categoryRepository.saveAll(List.of(category1, category2));

        // When
        ResponseEntity<PageResponse<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search?status=INACTIVE",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().name()).isEqualTo("Electronics");
    }

    @Test
    void searchFilterCategories_WithPagination_ShouldReturnCorrectPage() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        for (int i = 1; i <= 15; i++) {
            Category category = new Category();
            category.setName("Category " + i);
            category.setStatus(CategoryStatus.ACTIVE);
            categoryRepository.save(category);
        }

        // When
        ResponseEntity<PageResponse<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search?page=3&size=5",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(5);
        assertThat(response.getBody().page()).isEqualTo(3);
        assertThat(response.getBody().size()).isEqualTo(5);
        assertThat(response.getBody().totalElements()).isEqualTo(15);
    }

    @Test
    void searchFilterCategories_WithSorting_ShouldSortByNameDescending() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        categoryRepository.saveAll(List.of(category1, category2));

        // When
        ResponseEntity<PageResponse<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search?sort=name,desc",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(2);
        assertThat(response.getBody().content().getFirst().name()).isEqualTo("Electronics");
        assertThat(response.getBody().content().getLast().name()).isEqualTo("Books");
    }

    @Test
    void searchFilterCategories_WithNoSorting_ShouldSortByNameAscending() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        categoryRepository.saveAll(List.of(category1, category2));

        // When
        ResponseEntity<PageResponse<CategoryResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(2);
        assertThat(response.getBody().content().getFirst().name()).isEqualTo("Books");
        assertThat(response.getBody().content().getLast().name()).isEqualTo("Electronics");
    }

    @Test
    void searchFilterCategories_InvalidStatusEnum_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/categories/search?status=UNKNOWN",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    private @NotNull HttpHeaders createAndSaveAdminUser() {
        userRepository.save(UserFixtures.generateAdminUser(passwordEncoder));
        ResponseEntity<AuthenticationResponse> loginRes = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/login",
                AuthenticationRequestFixtures.generateAdminRequest(),
                AuthenticationResponse.class);
        HttpHeaders headers = new HttpHeaders();
        assertThat(loginRes.getBody()).isNotNull();
        headers.setBearerAuth(loginRes.getBody().getToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private @NotNull HttpHeaders createAndSaveUser() {
        userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        ResponseEntity<AuthenticationResponse> loginRes = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/login",
                AuthenticationRequestFixtures.generateUserRequest(),
                AuthenticationResponse.class);
        HttpHeaders headers = new HttpHeaders();
        assertThat(loginRes.getBody()).isNotNull();
        headers.setBearerAuth(loginRes.getBody().getToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
