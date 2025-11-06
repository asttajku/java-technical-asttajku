package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.config.JwtConfigProperties;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.model.UserFixtures;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserDetails userDetails;

    private JwtService jwtService;


    @BeforeEach
    void setup() {
        JwtConfigProperties jwtConfigProperties = new JwtConfigProperties();
        jwtConfigProperties.setSecret("5367566B59703373367639792F423F4528482B4D6251655468576D5A71347437");
        jwtService = new JwtService(jwtConfigProperties);
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(UUID.randomUUID());
        userDetails = user;
    }

    @Test
    void generateToken_ValidUserDetails_ShouldGenerateToken() {
        // When
        String token = jwtService.generateToken(userDetails);

        // Then
        assertThat(token).isNotNull().isNotEmpty();
        assertThat(token.split("\\.")).hasSize(3); // JWT should have three parts
    }

    @Test
    void generateToken_ExtraClaims_ShouldGenerateToken() {
        // Given
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("customClaim", "customValue");

        // When
        String token = jwtService.generateToken(extraClaims, userDetails);

        // Then
        assertThat(token).isNotNull().isNotEmpty();
    }

    @Test
    void extractUsername_ValidToken_ShouldReturnUserId() {
        // Given
        String token = jwtService.generateToken(userDetails);

        // When
        String username = jwtService.extractUserId(token);

        // Then
        assertThat(username).isEqualTo(userDetails.getUsername());
    }

    @Test
    void extractUserId_InvalidToken_ShouldReturnNull() {
        // Given
        String invalidToken = "invalid.token.here";

        // When
        String username = jwtService.extractUserId(invalidToken);

        // Then
        assertThat(username).isNull();
    }

    @Test
    void extractClaim_ValidToken_ShouldReturnClaim() {
        // Given
        String token = jwtService.generateToken(userDetails);

        // When
        String subject = jwtService.extractClaim(token, Claims::getSubject);

        // Then
        assertThat(subject).isEqualTo(userDetails.getUsername());
    }

    @Test
    void isTokenValid_ValidTokenAndUsernameMatches_ShouldReturnTrue() {
        // Given
        String token = jwtService.generateToken(userDetails);

        // When
        boolean isValid = jwtService.isTokenValid(token, userDetails);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    void isTokenValid_ValidTokenAndUsernameDoesNotMatch_ShouldReturnFalse() {
        // Given
        String token = jwtService.generateToken(userDetails);
        User differentUser = UserFixtures.generateUser123(passwordEncoder);
        differentUser.setId(UUID.randomUUID());
        userDetails = differentUser;

        // When
        boolean isValid = jwtService.isTokenValid(token, differentUser);

        // Then
        assertThat(isValid).isFalse();
    }

}
