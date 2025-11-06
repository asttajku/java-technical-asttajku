package com.infinum.technical.marketplace.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infinum.technical.marketplace.config.*;
import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.exception.CategoryExistsException;
import com.infinum.technical.marketplace.model.*;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.CategoryService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({SecurityConfig.class, ApplicationConfig.class, GlobalExceptionHandler.class})
class CategoryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JsonAccessDeniedHandler jsonAccessDeniedHandler;

    @MockitoBean
    private JsonAuthenticationEntryPoint jsonAuthenticationEntryPoint;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() throws Exception {
        doAnswer(inv -> {
            ServletRequest req = inv.getArgument(0);
            ServletResponse res = inv.getArgument(1);
            FilterChain chain = inv.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());

        // Mock JsonAuthenticationEntryPoint to return 401
        doAnswer(inv -> {
            HttpServletResponse response = inv.getArgument(1);
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return null;
        }).when(jsonAuthenticationEntryPoint).commence(any(), any(), any());

        // Mock JsonAccessDeniedHandler to return 403
        doAnswer(inv -> {
            HttpServletResponse response = inv.getArgument(1);
            response.setStatus(HttpStatus.FORBIDDEN.value());
            return null;
        }).when(jsonAccessDeniedHandler).handle(any(), any(), any());
    }

    @Test
    void createCategory_ValidArguments_ReturnsCreated() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(id);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("ADMIN"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(UUID.randomUUID());
        CategoryResponse res = CategoryResponseFixtures.returnCategoryResponse(category);

        given(categoryService.addCategory(any(CategoryRequest.class))).willReturn(res);

        // When
        mockMvc.perform(post("/api/v1/categories")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(res.name()))
                .andExpect(jsonPath("$.status").value(res.status()));

        // Then
        then(categoryService).should().addCategory(any(CategoryRequest.class));
    }

    @Test
    void createCategory_Unauthorized_ReturnsUnauthorized() throws Exception {
        // Given
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void createCategory_Forbidden_ReturnsForbidden() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(id);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        mockMvc.perform(post("/api/v1/categories")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void createCategory_InvalidArguments_ReturnsBadRequest() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(id);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("ADMIN"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateInvalidCategoryRequest();

        // When
        mockMvc.perform(post("/api/v1/categories")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void createCategory_NameAlreadyExists_ReturnsConflict() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(id);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("ADMIN"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        given(categoryService.addCategory(any(CategoryRequest.class)))
                .willThrow(new CategoryExistsException("Category with name" + req.name() + "already exists"));


        // When
        mockMvc.perform(post("/api/v1/categories")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());

        // Then
        then(categoryService).should().addCategory(any(CategoryRequest.class));
    }

    @Test
    void getAllCategories_ValidArguments_ReturnsOk() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User superAdminUser = UserFixtures.generateSuperAdminUser(passwordEncoder);
        superAdminUser.setId(id);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        superAdminUser,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        Category category1 = CategoryFixtures.generateElectronicsCategory();
        Category category2 = CategoryFixtures.generateBooksCategory();
        category1.setId(UUID.randomUUID());
        category2.setId(UUID.randomUUID());

        List<CategoryResponse> res = List.of(
                CategoryResponseFixtures.returnCategoryResponse(category1),
                CategoryResponseFixtures.returnCategoryResponse(category2)
        );

        given(categoryService.getAllCategories("name", "asc")).willReturn(res);

        // When
        mockMvc.perform(get("/api/v1/categories")
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(res.size()))
                .andExpect(jsonPath("$[0].name").value(res.getFirst().name()));

        // Then
        then(categoryService).should().getAllCategories("name", "asc");
    }

    @Test
    void getAllCategories_Unauthorized_ReturnsUnauthorized() throws Exception {
        // When
        mockMvc.perform(get("/api/v1/categories")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void getAllCategories_Forbidden_ReturnsForbidden() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(id);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        // When
        mockMvc.perform(get("/api/v1/categories")
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void updateCategory_ValidArguments_ReturnsOk() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        UUID categoryId = UUID.randomUUID();
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);
        CategoryResponse res = CategoryResponseFixtures.returnCategoryResponse(category);

        given(categoryService.updateCategory(any(UUID.class), any(CategoryRequest.class))).willReturn(res);

        // When
        mockMvc.perform(put("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(res.name()))
                .andExpect(jsonPath("$.status").value(res.status()));

        // Then
        then(categoryService).should().updateCategory(any(UUID.class), any(CategoryRequest.class));
    }

    @Test
    void updateCategory_Unauthorized_ReturnsUnauthorized() throws Exception {
        // Given
        UUID categoryId = UUID.randomUUID();
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        mockMvc.perform(put("/api/v1/categories/{id}", categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void updateCategory_Forbidden_ReturnsForbidden() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        UUID categoryId = UUID.randomUUID();
        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        // When
        mockMvc.perform(put("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void updateCategory_InvalidArguments_ReturnsBadRequest() throws Exception {
        // Given
        UUID categoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateInvalidCategoryRequest();

        // When
        mockMvc.perform(put("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void updateCategory_CategoryNotFound_ReturnsNotFound() throws Exception {
        // Given
        UUID categoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        given(categoryService.updateCategory(any(UUID.class), any(CategoryRequest.class)))
                .willThrow(new IllegalArgumentException("Category with id " + categoryId + " not found"));

        // When
        mockMvc.perform(put("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(categoryService).should().updateCategory(any(UUID.class), any(CategoryRequest.class));
    }

    @Test
    void updateCategory_NameAlreadyExists_ReturnsConflict() throws Exception {
        // Given
        UUID categoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        CategoryRequest req = CategoryRequestFixtures.generateElectronicsCategoryRequest();

        given(categoryService.updateCategory(any(UUID.class), any(CategoryRequest.class)))
                .willThrow(new CategoryExistsException("Category with name " + req.name() + " already exists"));

        // When
        mockMvc.perform(put("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());

        // Then
        then(categoryService).should().updateCategory(any(UUID.class), any(CategoryRequest.class));
    }

    @Test
    void toggleCategoryStatus_StatusInactive_ReturnsOkAndActiveStatus() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);
        category.setStatus(CategoryStatus.INACTIVE);
        CategoryStatusRequest request = CategoryRequestFixtures.generateActivateStatusRequest();
        CategoryResponse res = CategoryResponseFixtures.returnCategoryResponse(category);

        given(categoryService.updateCategoryStatus(any(UUID.class), any(CategoryStatusRequest.class))).willReturn(res);

        // When
        mockMvc.perform(patch("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(res.id().toString()))
                .andExpect(jsonPath("$.name").value(res.name()))
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        // Then
        then(categoryService).should().updateCategoryStatus(any(UUID.class), any(CategoryStatusRequest.class));
    }

    @Test
    void toggleCategoryStatus_Unauthorized_ReturnsUnauthorized() throws Exception {
        // Given
        UUID categoryId = UUID.randomUUID();

        // When
        mockMvc.perform(patch("/api/v1/categories/{id}", categoryId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void toggleCategoryStatus_Forbidden_ReturnsForbidden() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        UUID categoryId = UUID.randomUUID();

        // When
        mockMvc.perform(patch("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        // Then
        then(categoryService).shouldHaveNoInteractions();
    }

    @Test
    void toggleCategoryStatus_CategoryNotFound_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        UUID categoryId = UUID.randomUUID();
        CategoryStatusRequest request = CategoryRequestFixtures.generateActivateStatusRequest();
        given(categoryService.updateCategoryStatus(any(UUID.class), any(CategoryStatusRequest.class)))
                .willThrow(new IllegalArgumentException("Category with id " + categoryId + " not found"));

        // When
        mockMvc.perform(patch("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        // Then
        then(categoryService).should().updateCategoryStatus(any(UUID.class), any(CategoryStatusRequest.class));
    }

    @Test
    void toggleCategoryStatus_StatusInactive_ReturnsOkAndStatusActive() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);
        category.setStatus(CategoryStatus.ACTIVE);
        CategoryStatusRequest request = CategoryRequestFixtures.generateActivateStatusRequest();
        CategoryResponse res = CategoryResponseFixtures.returnCategoryResponse(category);

        given(categoryService.updateCategoryStatus(any(UUID.class), any(CategoryStatusRequest.class))).willReturn(res);

        // When
        mockMvc.perform(patch("/api/v1/categories/{id}", categoryId)
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(res.id().toString()))
                .andExpect(jsonPath("$.name").value(res.name()))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Then
        then(categoryService).should().updateCategoryStatus(any(UUID.class), any(CategoryStatusRequest.class));
    }

    @Test
    void searchFilterCategories_NoFilters_ShouldReturnAllCategories() throws Exception {
        // Given
        Category category1 = CategoryFixtures.generateBooksCategory();
        Category category2 = CategoryFixtures.generateElectronicsCategory();
        category1.setId(UUID.randomUUID());
        category2.setId(UUID.randomUUID());

        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );

        List<CategoryResponse> responses = List.of(
                CategoryResponseFixtures.returnCategoryResponse(category1),
                CategoryResponseFixtures.returnCategoryResponse(category2)
        );

        given(categoryService.searchFilterCategories(isNull(), isNull(), any(Pageable.class)))
                .willReturn(new PageImpl<>(responses, PageRequest.of(0, 20), responses.size()));

        // When & Then
        mockMvc.perform(get("/api/v1/categories/search")
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value(responses.getFirst().name()))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));

        then(categoryService).should().searchFilterCategories(isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void searchFilterCategories_FilterByName_ShouldReturnMatchingCategories() throws Exception {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(UUID.randomUUID());

        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );


        List<CategoryResponse> responses = List.of(
                CategoryResponseFixtures.returnCategoryResponse(category)
        );

        given(categoryService.searchFilterCategories(eq("electron"), eq(null), any(Pageable.class)))
                .willReturn(new PageImpl<>(responses, PageRequest.of(0, 20), responses.size()));

        // When & Then
        mockMvc.perform(get("/api/v1/categories/search")
                        .with(authentication(auth))
                        .param("name", "electron")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Electronics"))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(categoryService).should().searchFilterCategories(eq("electron"), eq(null), any(Pageable.class));
    }

    @Test
    void searchFilterCategories_FilterByActiveStatus_ShouldReturnActiveCategories() throws Exception {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(UUID.randomUUID());
        category.setStatus(CategoryStatus.ACTIVE);

        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );


        List<CategoryResponse> responses = List.of(
                CategoryResponseFixtures.returnCategoryResponse(category)
        );

        given(categoryService.searchFilterCategories(eq(null), eq(com.infinum.technical.marketplace.model.CategoryStatus.ACTIVE), any(Pageable.class)))
                .willReturn(new PageImpl<>(responses, PageRequest.of(0, 20), responses.size()));

        // When & Then
        mockMvc.perform(get("/api/v1/categories/search")
                        .with(authentication(auth))
                        .param("status", "ACTIVE")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(categoryService).should().searchFilterCategories(eq(null), eq(com.infinum.technical.marketplace.model.CategoryStatus.ACTIVE), any(Pageable.class));
    }

    @Test
    void searchFilterCategories_FilterByInactiveStatus_ShouldReturnInactiveCategories() throws Exception {
        // Given
        Category category = CategoryFixtures.generateBooksCategory();
        category.setId(UUID.randomUUID());
        category.setStatus(CategoryStatus.INACTIVE);

        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );


        List<CategoryResponse> responses = List.of(
                CategoryResponseFixtures.returnCategoryResponse(category)
        );

        given(categoryService.searchFilterCategories(eq(null), eq(com.infinum.technical.marketplace.model.CategoryStatus.INACTIVE), any(Pageable.class)))
                .willReturn(new PageImpl<>(responses, PageRequest.of(0, 20), responses.size()));

        // When & Then
        mockMvc.perform(get("/api/v1/categories/search")
                        .with(authentication(auth))
                        .param("status", "INACTIVE")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("INACTIVE"))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(categoryService).should().searchFilterCategories(eq(null), eq(com.infinum.technical.marketplace.model.CategoryStatus.INACTIVE), any(Pageable.class));
    }

    @Test
    void searchFilterCategories_FilterByNameAndStatus_ShouldReturnMatchingCategories() throws Exception {
        // Given
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(UUID.randomUUID());
        category.setStatus(CategoryStatus.ACTIVE);

        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );


        List<CategoryResponse> responses = List.of(
                CategoryResponseFixtures.returnCategoryResponse(category)
        );

        given(categoryService.searchFilterCategories(eq("electron"), eq(com.infinum.technical.marketplace.model.CategoryStatus.ACTIVE), any(Pageable.class)))
                .willReturn(new PageImpl<>(responses, PageRequest.of(0, 20), responses.size()));

        // When & Then
        mockMvc.perform(get("/api/v1/categories/search")
                        .with(authentication(auth))
                        .param("name", "electron")
                        .param("status", "ACTIVE")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Electronics"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(categoryService).should().searchFilterCategories(eq("electron"), eq(com.infinum.technical.marketplace.model.CategoryStatus.ACTIVE), any(Pageable.class));
    }

    @Test
    void searchFilterCategories_NoMatchingCategories_ShouldReturnEmptyPage() throws Exception {
        // Given
        List<CategoryResponse> responses = List.of();

        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateSuperAdminUser(passwordEncoder);
        user.setId(userId);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("SUPER_ADMIN"))
                );


        given(categoryService.searchFilterCategories(eq("nonexistent"), eq(com.infinum.technical.marketplace.model.CategoryStatus.INACTIVE), any(Pageable.class)))
                .willReturn(new PageImpl<>(responses, PageRequest.of(0, 20), 0));

        // When & Then
        mockMvc.perform(get("/api/v1/categories/search")
                        .with(authentication(auth))
                        .param("name", "nonexistent")
                        .param("status", "INACTIVE")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));

        then(categoryService).should().searchFilterCategories(eq("nonexistent"), eq(com.infinum.technical.marketplace.model.CategoryStatus.INACTIVE), any(Pageable.class));
    }

}
