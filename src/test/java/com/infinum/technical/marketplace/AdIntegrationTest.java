package com.infinum.technical.marketplace;

import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.model.*;
import com.infinum.technical.marketplace.repository.AdRepository;
import com.infinum.technical.marketplace.repository.CategoryRepository;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.ImageStorageService;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Import(TestcontainersConfiguration.class)
class AdIntegrationTest {

    @LocalServerPort
    protected int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AdRepository adRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private ImageStorageService imageStorageService;

    private final String baseUrl = "http://localhost:";

    @BeforeEach
    void setUp() {
        adRepository.deleteAll();
        userRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void createAd_WithValidData_ShouldReturnCreated() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        UUID categoryId = categoryRepository.save(CategoryFixtures.generateElectronicsCategory()).getId();

        List<Image> mockImages = List.of(ImageFixtures.generateJpegImage());
        given(imageStorageService.uploadImages(any())).willReturn(mockImages);
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(categoryId);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));
        body.add("images", new ByteArrayResource("image1".getBytes()) {
            @Override
            public String getFilename() {
                return "image1.jpg";
            }
        });

        // When
        ResponseEntity<AdResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(body, headers),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo(adRequest.title());
        assertThat(response.getBody().images()).hasSize(1);
    }

    @Test
    void createAd_WithBlankTitle_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        AdRequest adRequest = AdRequestFixtures.generateAdRequestWithBlankTitle(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).contains("Validation failed for one or more fields");
    }

    @Test
    void createAd_WithNegativePrice_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        AdRequest adRequest = AdRequestFixtures.generateAdRequestWithNegativePrice(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).contains("Validation failed for one or more fields");
    }

    @Test
    void createAd_WithoutImages_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));
        // No images added

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void createAd_WithInvalidCategory_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        List<Image> mockImage = List.of(ImageFixtures.generateJpegImage());
        given(imageStorageService.uploadImages(any())).willReturn(mockImage);

        UUID nonExistentCategoryId = UUID.randomUUID();
        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(nonExistentCategoryId);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));
        body.add("images", new ByteArrayResource("image1".getBytes()) {
            @Override
            public String getFilename() {
                return "image1.jpg";
            }
        });

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void createAd_WithoutAuth_ShouldReturnUnauthorized() {
        // Given
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(category.getId());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));
        body.add("images", new ByteArrayResource("image1".getBytes()) {
            @Override
            public String getFilename() {
                return "image1.jpg";
            }
        });

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void getAdById_WithValidId_ShouldReturnAd() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<AdResponse> response = restTemplate.getForEntity(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo(savedAd.getTitle());
    }

    @Test
    void getAdById_WithInvalidId_ShouldReturnNotFound() {
        // Given
        UUID nonExistentAdId = UUID.randomUUID();

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.getForEntity(
                baseUrl + port + "/api/v1/ads/" + nonExistentAdId,
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void getAllAds_NoFilters_ShouldReturnAllActiveAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(2);
    }

    @Test
    void getAllAds_WithTitleFilter_ShouldReturnFilteredAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?title=BMW",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad1.getTitle());
    }

    @Test
    void getAllAds_WithNoMatchingFilters_ShouldReturnEmpty() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?title=NonExistent",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).isEmpty();
    }

    @Test
    void getAllAds_WithMinPriceFilter_ShouldReturnFilteredAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?minPrice=1000",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad1.getTitle());
    }

    @Test
    void getAllAds_WithMaxPriceFilter_ShouldReturnFilteredAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?maxPrice=1000",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad2.getTitle());
    }

    @Test
    void getAllAds_WithCategoryFilter_ShouldReturnFilteredAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category electronicsCategory = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        Category vehiclesCategory = categoryRepository.save(CategoryFixtures.generateCarsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, vehiclesCategory, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, electronicsCategory, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?categoryId=" + electronicsCategory.getId(),
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad2.getTitle());
    }

    @Test
    void getAllAds_WithSorting_ShouldReturnSortedAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?sort=price,asc",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(2);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad2.getTitle());
    }

    @Test
    void getAllAds_WithConditionFilter_ShouldReturnFilteredAds() {
        // Given
        User user = userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdSearchResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?condition=USED",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad2.getTitle());
    }

    @Test
    void getAllAds_WithWrongConditionFilter_ShouldReturnBadRequest() {
        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads?condition=INVALID_CONDITION",
                HttpMethod.GET,
                null,
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).contains("No enum constant");
    }

    @Test
    void updateAd_OwnerUpdatesActiveAd_ShouldReturnUpdatedAd() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category oldCategory = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        Category newCategory = categoryRepository.save(CategoryFixtures.generateCarsCategory());

        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, oldCategory, List.of(ImageFixtures.generateJpegImage()));
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(newCategory.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<AdResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo(adRequest.title());
        assertThat(response.getBody().category()).isEqualTo(newCategory.getName());
    }

    @Test
    void updateAd_OwnerUpdatesExpiredAd_ShouldRepublishWithNewExpiration() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        ad.setAdStatus(AdStatus.EXPIRED);
        ad.setExpiresAt(LocalDateTime.now().minusDays(5));
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<AdResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();

        Advertisement updatedAd = adRepository.findById(savedAd.getId()).orElseThrow();
        assertThat(updatedAd.getAdStatus()).isEqualTo(AdStatus.ACTIVE);
        assertThat(updatedAd.getExpiresAt()).isAfter(LocalDateTime.now().plusDays(29));
    }

    @Test
    void updateAd_WithNewImages_ShouldAddImages() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement savedAd = adRepository.save(ad);

        List<Image> mockImages = List.of(ImageFixtures.generatePngImage());
        given(imageStorageService.uploadImages(any())).willReturn(mockImages);
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));
        body.add("images", new ByteArrayResource("image2".getBytes()) {
            @Override
            public String getFilename() {
                return "image2.png";
            }
        });

        // When
        ResponseEntity<AdResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().images()).hasSize(2);
    }

    @Test
    void updateAd_DeleteImages_ShouldRemoveImagesFromDatabase() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        List<Image> images = List.of(ImageFixtures.generateJpegImage(), ImageFixtures.generatePngImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateAdUpdateRequestWithImagesToDelete(
                category.getId(),
                images.getFirst().getS3Key()
        );

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<AdResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().images()).hasSize(1);
        assertThat(response.getBody().images().getFirst().s3Key()).isEqualTo(images.get(1).getS3Key());
    }

    @Test
    void updateAd_DeleteAndAddImages_ShouldHandleBothOperations() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        List<Image> images = List.of(ImageFixtures.generateJpegImage(), ImageFixtures.generatePngImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement savedAd = adRepository.save(ad);

        List<Image> mockNewImages = List.of(ImageFixtures.generatePngImage());
        given(imageStorageService.uploadImages(any())).willReturn(mockNewImages);
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateAdUpdateRequestWithImagesToDelete(
                category.getId(),
                images.getFirst().getS3Key()
        );

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));
        body.add("images", new ByteArrayResource("image3".getBytes()) {
            @Override
            public String getFilename() {
                return "image3.png";
            }
        });

        // When
        ResponseEntity<AdResponse> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                AdResponse.class
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().images()).hasSize(2);
        assertThat(response.getBody().images().stream().anyMatch(img -> img.s3Key().equals(images.get(1).getS3Key()))).isTrue();
    }

    @Test
    void updateAd_WithoutAuthentication_ShouldReturnUnauthorized() {
        // Given
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + UUID.randomUUID(),
                HttpMethod.PUT,
                new HttpEntity<>(body),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void updateAd_NonOwnerNonAdmin_ShouldReturnForbidden() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User owner = userRepository.save(UserFixtures.generateUser321(passwordEncoder));
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad = AdFixtures.generateUsedElectronicsAd(owner, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement savedAd = adRepository.save(ad);

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void updateAd_NonExistentAd_ShouldReturnNotFound() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + UUID.randomUUID(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void updateAd_TryToDeleteAllImages_ShouldReturnBadRequest() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateAdUpdateRequestWithImagesToDelete(
                category.getId(),
                images.getFirst().getS3Key()
        );

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).contains("An advertisement must have at least 1 image(s)");
    }

    @Test
    void updateAd_CategoryNotFound_ShouldReturnNotFound() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());
        UUID nonExistentCategoryId = UUID.randomUUID();

        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(nonExistentCategoryId);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void updateAd_DeletedAd_ShouldReturnGone() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        ad.setAdStatus(AdStatus.DELETED);
        Advertisement savedAd = adRepository.save(ad);

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        AdUpdateRequest adRequest = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("request", new HttpEntity<>(adRequest, createJsonHeaders()));

        // When
        ResponseEntity<ProblemDetail> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/ads/" + savedAd.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                ProblemDetail.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(410);
    }

    private HttpHeaders createJsonHeaders() {
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        return jsonHeaders;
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
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return headers;
    }
}
