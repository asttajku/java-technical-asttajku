package com.infinum.technical.marketplace;

import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.exception.UserExistsException;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.model.UserFixtures;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.JwtService;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Import(TestcontainersConfiguration.class)
class AuthenticationIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final String baseUrl = "http://localhost:";

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void register_ValidArguments_Returns200() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        // When
        ResponseEntity<AuthenticationResponse> res = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                req,
                AuthenticationResponse.class);

        // Then
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void register_DuplicateEmail_Returns409() {
        // Given
        userRepository.save(UserFixtures.generateUser123(passwordEncoder)); // email: user@example.com

        // When
        ResponseEntity<AuthenticationResponse> res = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                RegisterRequestFixtures.generateDuplicateEmailRequest(), // email: user@example.com
                AuthenticationResponse.class);

        // Then
        assertThat(res.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)).isTrue();
    }

    @Test
    void register_DuplicateUsername_Returns409() {
        // Given
        userRepository.save(UserFixtures.generateUser123(passwordEncoder)); // username: user123

        // When
        ResponseEntity<AuthenticationResponse> res = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                RegisterRequestFixtures.generateDuplicateUsernameRequest(), // username: user123
                AuthenticationResponse.class);

        // Then
        assertThat(res.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)).isTrue();
    }

    @Test
    void register_DuplicatePhoneNumber_Returns409() {
        // Given
        userRepository.save(UserFixtures.generateUser123(passwordEncoder)); // phoneNumber: +38598371372

        // When
        ResponseEntity<AuthenticationResponse> res = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                RegisterRequestFixtures.generateDuplicatePhoneNumberRequest(), // phoneNumber: +38598371372
                AuthenticationResponse.class);

        // Then
        assertThat(res.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)).isTrue();
    }

    @Test
    void register_InvalidEmailFormat_Returns400() {
        // When
        ResponseEntity<UserExistsException> response = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                RegisterRequestFixtures.generateInvalidEmailRequest(),
                UserExistsException.class);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    void register_ValidArguments_TokenIsValid() {
        // Given
        ResponseEntity<AuthenticationResponse> response = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                RegisterRequestFixtures.generateUserRequest(),
                AuthenticationResponse.class);

        // When / Then
        assertThat(response.getBody()).isNotNull();
        String token = response.getBody().getToken();

        String id = jwtService.extractUserId(token); // extracts subject (id)
        assertThat(id).isNotEmpty();

        User user = userRepository.findById(UUID.fromString(id)).orElseThrow();
        assertThat(jwtService.isTokenValid(token, user)).isTrue();
    }

    @Test
    void register_MissingRequiredField_Returns400() {
        // When
        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/register",
                RegisterRequestFixtures.generateInvalidEmailRequest(),
                String.class);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).contains("Validation failed for one or more fields");
    }

    @Test
    void registerAdmin_ValidArguments_Returns200() {
        // Given
        HttpHeaders headers = createAndSaveSuperAdminUser();

        // When
        ResponseEntity<AuthenticationResponse> res = restTemplate.exchange(
                baseUrl + port + "/api/v1/auth/register/admin",
                HttpMethod.POST,
                new HttpEntity<>(RegisterRequestFixtures.generateAdminRequest(), headers),
                AuthenticationResponse.class);

        // Then
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void registerAdmin_MissingUsername_Returns400() {
        // Given
        HttpHeaders headers = createAndSaveSuperAdminUser();

        // When
        ResponseEntity<String> res = restTemplate.exchange(
                baseUrl + port + "/api/v1/auth/register/admin",
                HttpMethod.POST,
                new HttpEntity<>(RegisterRequestFixtures.generateBlankUsernameRequest(), headers),
                String.class);

        // Then
        assertThat(res.getStatusCode().value()).isEqualTo(400);
        assertThat(res.getBody()).contains("Username is required");
    }

    @Test
    void login_ValidCredentials_Returns200() {
        // Given
        userRepository.save(UserFixtures.generateUser123(passwordEncoder));

        // When
        ResponseEntity<AuthenticationResponse> response = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/login",
                AuthenticationRequestFixtures.generateUserRequest(),
                AuthenticationResponse.class);

        // Then
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getToken()).isNotBlank();
    }

    @Test
    void login_NonExistentUser_Returns401() {
        // When
        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/login",
                AuthenticationRequestFixtures.generateUserRequest(),
                String.class);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).contains("Bad credentials");
    }

    @Test
    void login_InvalidCredentials_Returns401() {
        // Given
        userRepository.save(UserFixtures.generateUser123(passwordEncoder));

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/login",
                AuthenticationRequestFixtures.generateWrongPassword(),
                String.class);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).contains("Bad credentials");
    }

    private @NotNull HttpHeaders createAndSaveSuperAdminUser() {
        userRepository.save(UserFixtures.generateSuperAdminUser(passwordEncoder));
        ResponseEntity<AuthenticationResponse> loginRes = restTemplate.postForEntity(
                baseUrl + port + "/api/v1/auth/login",
                AuthenticationRequestFixtures.generateSuperAdminRequest(),
                AuthenticationResponse.class);
        HttpHeaders headers = new HttpHeaders();
        assertThat(loginRes.getBody()).isNotNull();
        headers.setBearerAuth(loginRes.getBody().getToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
