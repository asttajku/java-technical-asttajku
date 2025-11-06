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
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Import(TestcontainersConfiguration.class)
class UserIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdRepository adRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @MockitoBean
    private ImageStorageService imageStorageService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final String baseUrl = "http://localhost:";

    @BeforeEach
    void setUp() {
        adRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void getCurrentUserData_ValidToken_ShouldReturnUserData() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        AuthenticationRequest req = AuthenticationRequestFixtures.generateUserRequest();

        // When
        ResponseEntity<UserResponse> res = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me",
                HttpMethod.GET,
                new HttpEntity<>(req, headers),
                UserResponse.class);

        // Then
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
        assertNotNull(res.getBody());
        assertThat(res.getBody().email()).isEqualTo(req.getEmail());
    }

    @Test
    void getCurrentUserData_InvalidToken_ShouldReturn401() {
        // Given
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("invalid.token.here");

        // When
        ResponseEntity<UserResponse> res = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me",
                HttpMethod.GET,
                new HttpEntity<>(AuthenticationRequestFixtures.generateUserRequest(), headers),
                UserResponse.class);

        // Then
        assertThat(res.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void getAllUsers_WithNoFilters_ShouldReturnAllUsers() {
        // Given
        HttpHeaders headers = createAndSaveAdminUser();

        // When
        ResponseEntity<PageResponse<UserResponse>> res = restTemplate.exchange(
                baseUrl + port + "/api/v1/users",
                HttpMethod.GET,
                new HttpEntity<>(RegisterRequestFixtures.generateAdminRequest(), headers),
                new ParameterizedTypeReference<>() {
                });

        // Then
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void getAllUsers_WithSearch_ShouldReturnAllUsers() {
        // Given
        userRepository.save(UserFixtures.generateUser123(passwordEncoder));
        HttpHeaders headers = createAndSaveAdminUser();

        // When
        ResponseEntity<PageResponse<UserResponse>> res = restTemplate.exchange(
                baseUrl + port + "/api/v1/users?search=user1",
                HttpMethod.GET,
                new HttpEntity<>(AuthenticationRequestFixtures.generateAdminRequest(), headers),
                new ParameterizedTypeReference<>() {
                });

        // Then
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
        assertNotNull(res.getBody());
        assertThat(res.getBody().totalElements()).isEqualTo(1);
    }

    @Test
    void getCurrentUserAds_WithValidUser_ShouldReturnUserAds() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        headers.setContentType(MediaType.APPLICATION_JSON); // Set content type to JSON for GET request
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));

        adRepository.saveAll(List.of(ad1, ad2));

        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me/ads",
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
    void getCurrentUserAds_WithActiveFilter_ShouldReturnActiveUserAds() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        headers.setContentType(MediaType.APPLICATION_JSON); // Set content type to JSON for GET request
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));
        ad2.setAdStatus(AdStatus.EXPIRED);

        adRepository.saveAll(List.of(ad1, ad2));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me/ads?status=ACTIVE",
                HttpMethod.GET,
                new HttpEntity<>(headers),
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
    void getCurrentUserAds_WithExpiredFilter_ShouldReturnExpiredUserAds() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        headers.setContentType(MediaType.APPLICATION_JSON); // Set content type to JSON for GET request
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));
        ad2.setAdStatus(AdStatus.EXPIRED);

        adRepository.saveAll(List.of(ad1, ad2));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me/ads?status=EXPIRED",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                }
        );

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).hasSize(1);
        assertThat(response.getBody().content().getFirst().title()).isEqualTo(ad2.getTitle());
        assertThat(response.getBody().content().getFirst().expiresAt()).isNotNull();
    }

    @Test
    void getCurrentUserAds_WithDeletedFilter_ShouldReturnDeletedUserAds() {
        // Given
        HttpHeaders headers = createAndSaveUser();
        headers.setContentType(MediaType.APPLICATION_JSON); // Set content type to JSON for GET request
        User user = userRepository.findAll().getFirst();
        Category category = categoryRepository.save(CategoryFixtures.generateElectronicsCategory());

        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category, List.of(ImageFixtures.generateJpegImage()));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, List.of(ImageFixtures.generatePngImage()));
        ad2.setAdStatus(AdStatus.DELETED);

        adRepository.saveAll(List.of(ad1, ad2));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpg");

        // When
        ResponseEntity<PageResponse<AdResponse>> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me/ads?status=DELETED",
                HttpMethod.GET,
                new HttpEntity<>(headers),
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
    void getCurrentUserAds_WithoutAuth_ShouldReturnUnauthorized() {
        // When
        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + port + "/api/v1/users/me/ads",
                HttpMethod.GET,
                null,
                String.class
        );

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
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
