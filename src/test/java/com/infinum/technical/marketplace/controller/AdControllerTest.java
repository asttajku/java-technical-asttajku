package com.infinum.technical.marketplace.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infinum.technical.marketplace.config.*;
import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.exception.AdNotFoundException;
import com.infinum.technical.marketplace.exception.CategoryNotFoundException;
import com.infinum.technical.marketplace.exception.ExpiredAdException;
import com.infinum.technical.marketplace.exception.ImageUploadException;
import com.infinum.technical.marketplace.model.*;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.AdService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, ApplicationConfig.class})
class AdControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AdService adService;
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
    private PasswordEncoder passwordEncoder;
    @Autowired
    private ObjectMapper objectMapper;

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
    void createAd_WithValidData_ReturnsCreatedAd() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        AdResponse createdAd = AdResponseFixtures.generateAdResponseFromAd(ad);

        MockMultipartFile file1 = new MockMultipartFile(
                "images",
                "image1.jpg",
                "image/jpeg",
                "DummyImageContent1".getBytes()
        );

        MockMultipartFile file2 = new MockMultipartFile(
                "images",
                "image2.jpg",
                "image/jpeg",
                "DummyImageContent2".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adRequest)
        );

        given(adService.createAd(any(AdRequest.class), any(), eq(userId)))
                .willReturn(createdAd);

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                        .file(requestPart)
                        .file(file1)
                        .file(file2)
                        .with(authentication(auth))
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                ).andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(createdAd.title()))
                .andExpect(jsonPath("$.description").value(ad.getDescription()))
                .andExpect(jsonPath("$.images").isArray())
                .andExpect(jsonPath("$.images.length()").value(2))
                .andExpect(jsonPath("$.price").value(ad.getPrice().doubleValue()))
                .andExpect(jsonPath("$.category").value(category.getName()));

        // Then
        then(adService).should().createAd(any(AdRequest.class), any(), eq(userId));
    }

    @Test
    void createAd_WithoutAuthentication_ReturnsUnauthorized() throws Exception {
        // Given
        UUID categoryId = UUID.randomUUID();
        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(categoryId);

        MockMultipartFile file1 = new MockMultipartFile(
                "images",
                "image1.jpg",
                "image/jpeg",
                "DummyImageContent1".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                .file(requestPart)
                .file(file1)
                .contentType(MediaType.MULTIPART_FORM_DATA)
        ).andExpect(status().isUnauthorized());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void createAd_WithBlankTitle_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();

        AdRequest invalidRequest = AdRequestFixtures.generateAdRequestWithBlankTitle(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );


        MockMultipartFile imageFile = new MockMultipartFile(
                "images",
                "image.jpg",
                "image/jpeg",
                "image content".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(invalidRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                        .file(requestPart)
                        .file(imageFile)
                        .with(authentication(auth))
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void createAd_WithNegativePrice_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();

        AdRequest invalidRequest = AdRequestFixtures.generateAdRequestWithNegativePrice(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile imageFile = new MockMultipartFile(
                "images",
                "image.jpg",
                "image/jpeg",
                "image content".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(invalidRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                        .file(requestPart)
                        .file(imageFile)
                        .with(authentication(auth))
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void createAd_WithNullCategoryId_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        AdRequest invalidRequest = AdRequestFixtures.generateAdRequestWithNullCategoryId();

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile imageFile = new MockMultipartFile(
                "images",
                "image.jpg",
                "image/jpeg",
                "image content".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(invalidRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                        .file(requestPart)
                        .file(imageFile)
                        .with(authentication(auth))
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void createAd_WithNoImages_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();

        AdRequest validRequest = AdRequestFixtures.generateValidAdRequest(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(validRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                        .file(requestPart)
                        .with(authentication(auth))
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void createAd_WithTitleTooShort_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();

        AdRequest invalidRequest = AdRequestFixtures.generateAdRequestWithShortTitle(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile imageFile = new MockMultipartFile(
                "images",
                "image.jpg",
                "image/jpeg",
                "image content".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(invalidRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads")
                        .file(requestPart)
                        .file(imageFile)
                        .with(authentication(auth))
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void getAllAds_NoFilters_ShouldReturnAllAds() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<AdSearchResponse> adSearchResponsesList = List.of(AdSearchResponseFixtures.generateAdSearchResponse(ad));
        Page<AdSearchResponse> adSearchResponsesPage = new PageImpl<>(
                adSearchResponsesList,
                PageRequest.of(0, 20),
                adSearchResponsesList.size());

        given(adService.getAllAds(isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .willReturn(adSearchResponsesPage);

        // When
        mockMvc.perform(get("/api/v1/ads")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(adSearchResponsesList.size()))
                .andExpect(jsonPath("$.content[0].title").value(ad.getTitle()))
                .andExpect(jsonPath("$.content[0].price").value(ad.getPrice().doubleValue()))
                .andExpect(jsonPath("$.content[0].category").value(category.getName()));

        // Then
        then(adService).should().getAllAds(isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void getAllAds_WithFilters_ShouldReturnFilteredAds() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<AdSearchResponse> adSearchResponsesList = List.of(AdSearchResponseFixtures.generateAdSearchResponse(ad));
        Page<AdSearchResponse> adSearchResponsesPage = new PageImpl<>(
                adSearchResponsesList,
                PageRequest.of(0, 20),
                adSearchResponsesList.size());

        given(adService.getAllAds(
                eq("Laptop"),
                eq(categoryId),
                eq(Condition.USED),
                eq(null),
                eq(null),
                any(Pageable.class)))
                .willReturn(adSearchResponsesPage);

        // When
        mockMvc.perform(get("/api/v1/ads")
                        .param("title", "Laptop")
                        .param("categoryId", categoryId.toString())
                        .param("condition", "USED")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(adSearchResponsesList.size()))
                .andExpect(jsonPath("$.content[0].title").value(ad.getTitle()))
                .andExpect(jsonPath("$.content[0].price").value(ad.getPrice().doubleValue()))
                .andExpect(jsonPath("$.content[0].category").value(category.getName()));

        // Then
        then(adService).should().getAllAds(
                eq("Laptop"),
                eq(categoryId),
                eq(Condition.USED),
                eq(null),
                eq(null),
                any(Pageable.class));
    }

    @Test
    void getAllAds_InvalidConditionEnum_ReturnsBadRequest() throws Exception {
        // When
        mockMvc.perform(get("/api/v1/ads")
                        .param("condition", "INVALID_CONDITION")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void getAdById_WithValidId_ReturnsAd() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        UUID adId = UUID.randomUUID();
        ad.setId(adId);

        AdResponse adResponse = AdResponseFixtures.generateAdResponseFromAd(ad);

        given(adService.getAdById(adId)).willReturn(adResponse);

        // When
        mockMvc.perform(get("/api/v1/ads/{id}", adId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(adResponse.title()))
                .andExpect(jsonPath("$.description").value(ad.getDescription()))
                .andExpect(jsonPath("$.price").value(ad.getPrice().doubleValue()))
                .andExpect(jsonPath("$.images").isArray())
                .andExpect(jsonPath("$.images.length()").value(2))
                .andExpect(jsonPath("$.category").value(category.getName()));

        // Then
        then(adService).should().getAdById(adId);
    }

    @Test
    void getAdById_WithInvalidId_ReturnsNotFound() throws Exception {
        // Given
        UUID invalidAdId = UUID.randomUUID();

        given(adService.getAdById(invalidAdId))
                .willThrow(new AdNotFoundException("Advertisement not found"));

        // When
        mockMvc.perform(get("/api/v1/ads/{id}", invalidAdId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Advertisement Not Found"))
                .andExpect(jsonPath("$.detail").value("Advertisement not found"));

        // Then
        then(adService).should().getAdById(invalidAdId);
    }

    @Test
    void updateAd_OwnerUpdatesActiveAd_ReturnsUpdatedAd() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        UUID adId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        AdResponse updatedAdResponse = AdResponseFixtures.generateAdResponseFromAd(ad);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user)))
                .willReturn(updatedAdResponse);

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(updatedAdResponse.title()))
                .andExpect(jsonPath("$.description").value(updatedAdResponse.description()))
                .andExpect(jsonPath("$.price").value(updatedAdResponse.price().doubleValue()))
                .andExpect(jsonPath("$.category").value(updatedAdResponse.category()));

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user));
    }

    @Test
    void updateAd_WithNewImages_ReturnsUpdatedAdWithNewImages() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(owner, category, images);
        UUID adId = UUID.randomUUID();
        ad.setId(adId);

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);
        AdResponse updatedAdResponse = AdResponseFixtures.generateAdResponseFromAd(ad);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        owner,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile file1 = new MockMultipartFile(
                "images",
                "newimage1.jpg",
                "image/jpeg",
                "NewDummyImageContent1".getBytes()
        );

        MockMultipartFile file2 = new MockMultipartFile(
                "images",
                "newimage2.jpg",
                "image/jpeg",
                "NewDummyImageContent2".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), any(), eq(owner)))
                .willReturn(updatedAdResponse);

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .file(file1)
                        .file(file2)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(updatedAdResponse.title()))
                .andExpect(jsonPath("$.images").isArray());

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), any(), eq(owner));
    }

    @Test
    void updateAd_AdminUpdatesActiveAd_ReturnsUpdatedAd() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User admin = UserFixtures.generateAdminUser(passwordEncoder);
        admin.setId(userId);

        UUID categoryId = UUID.randomUUID();
        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(admin, category, images);
        UUID adId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        AdResponse updatedAdResponse = AdResponseFixtures.generateAdResponseFromAd(ad);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        admin,
                        null,
                        List.of(new SimpleGrantedAuthority("ADMIN"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(admin)))
                .willReturn(updatedAdResponse);

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(updatedAdResponse.title()))
                .andExpect(jsonPath("$.description").value(updatedAdResponse.description()))
                .andExpect(jsonPath("$.price").value(updatedAdResponse.price().doubleValue()))
                .andExpect(jsonPath("$.category").value(updatedAdResponse.category()));

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(admin));
    }

    @Test
    void updateAd_WithoutAuthentication_ReturnsUnauthorized() throws Exception {
        // Given
        UUID adId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isUnauthorized());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void updateAd_NonExistentAd_ReturnsNotFound() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID adId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user)))
                .willThrow(new AdNotFoundException("Advertisement not found"));

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Advertisement Not Found"))
                .andExpect(jsonPath("$.detail").value("Advertisement not found"));

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user));
    }

    @Test
    void updateAd_NonOwnerNonAdmin_ReturnsForbidden() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID adId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user)))
                .willThrow(new SecurityException("You do not have permission to edit this ad"));

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isForbidden());

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user));
    }

    @Test
    void updateAd_DeletedAd_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID adId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user)))
                .willThrow(new ExpiredAdException("Deleted ads cannot be edited"));

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isGone());

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user));
    }

    @Test
    void updateAd_CategoryNotFound_ReturnsNotFound() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID adId = UUID.randomUUID();
        UUID invalidCategoryId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(invalidCategoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user)))
                .willThrow(new CategoryNotFoundException("Category not found"));

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category Not Found"))
                .andExpect(jsonPath("$.detail").value("Category not found"));

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), isNull(), eq(user));
    }

    @Test
    void updateAd_ExceedMaxImages_ReturnsBadRequest() throws Exception {
        // Given
        UUID userId = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(userId);

        UUID categoryId = UUID.randomUUID();
        UUID adId = UUID.randomUUID();

        AdUpdateRequest adUpdateRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(categoryId);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("USER"))
                );

        MockMultipartFile file1 = new MockMultipartFile(
                "images",
                "image1.jpg",
                "image/jpeg",
                "DummyImageContent1".getBytes()
        );

        MockMultipartFile file2 = new MockMultipartFile(
                "images",
                "image2.jpg",
                "image/jpeg",
                "DummyImageContent2".getBytes()
        );

        MockMultipartFile file3 = new MockMultipartFile(
                "images",
                "image3.jpg",
                "image/jpeg",
                "DummyImageContent3".getBytes()
        );

        MockMultipartFile file4 = new MockMultipartFile(
                "images",
                "image4.jpg",
                "image/jpeg",
                "DummyImageContent4".getBytes()
        );

        MockMultipartFile file5 = new MockMultipartFile(
                "images",
                "image5.jpg",
                "image/jpeg",
                "DummyImageContent5".getBytes()
        );

        MockMultipartFile file6 = new MockMultipartFile(
                "images",
                "image6.jpg",
                "image/jpeg",
                "DummyImageContent6".getBytes()
        );

        MockMultipartFile requestPart = new MockMultipartFile(
                "request",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(adUpdateRequest)
        );

        given(adService.updateAd(eq(adId), any(AdUpdateRequest.class), any(), eq(user)))
                .willThrow(new ImageUploadException("A maximum of 5 images are allowed"));

        // When
        mockMvc.perform(multipart("/api/v1/ads/{id}", adId)
                        .file(requestPart)
                        .file(file1)
                        .file(file2)
                        .file(file3)
                        .file(file4)
                        .file(file5)
                        .file(file6)
                        .with(authentication(auth))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).should().updateAd(eq(adId), any(AdUpdateRequest.class), any(), eq(user));
    }
}
