package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.exception.UserExistsException;
import com.infinum.technical.marketplace.model.Role;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.model.UserFixtures;
import com.infinum.technical.marketplace.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;
    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void register_ValidRequest_ShouldReturnAuthenticationResponse() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(any(String.class)))
                .willReturn(Optional.empty());
        given(userRepository.findByUsername(any(String.class)))
                .willReturn(Optional.empty());
        given(userRepository.findByPhoneNumber(any(String.class)))
                .willReturn(Optional.empty());
        given(passwordEncoder.encode(any(String.class)))
                .willReturn("exampleEncodedPassword");
        given(jwtService.generateToken(any(User.class)))
                .willReturn("exampleToken");

        // When
        AuthenticationResponse response = authenticationService.register(req);

        // Then
        then(userRepository).should().findByEmail(req.email());
        then(userRepository).should().findByUsername(req.username());
        then(userRepository).should().findByPhoneNumber(req.phoneNumber());
        then(passwordEncoder).should().encode(req.password());
        then(userRepository).should().save(any(User.class));
        then(jwtService).should().generateToken(any(User.class));

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("exampleToken");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(3600L);

        verify(passwordEncoder).encode("StrongPwd!23");
        verify(userRepository).save(argThat(savedUser ->
                savedUser.getRole().equals(Role.USER)
                        && savedUser.getEmail().equals("user@example.com")
        ));
    }

    @Test
    void register_ExistingEmail_ShouldThrowUserExistsException() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(req.email()))
                .willReturn(Optional.of(new User()));

        // When
        try {
            authenticationService.register(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(UserExistsException.class)
                    .hasMessageContaining("Email already in use");
        }

        // Then
        then(userRepository).shouldHaveNoMoreInteractions();
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

    @Test
    void register_ExistingUsername_ShouldThrowUserExistsException() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(req.email()))
                .willReturn(Optional.empty());
        given(userRepository.findByUsername(req.username()))
                .willReturn(Optional.of(new User()));

        // When
        try {
            authenticationService.register(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(UserExistsException.class)
                    .hasMessageContaining("Username already in use");
        }

        // Then
        then(userRepository).should().findByEmail(req.email());
        then(userRepository).should().findByUsername(req.username());
        then(userRepository).shouldHaveNoMoreInteractions();
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

    @Test
    void register_ExistingPhoneNumber_ShouldThrowUserExistsException() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(req.email()))
                .willReturn(Optional.empty());
        given(userRepository.findByUsername(req.username()))
                .willReturn(Optional.empty());
        given(userRepository.findByPhoneNumber(req.phoneNumber()))
                .willReturn(Optional.of(new User()));

        // When
        try {
            authenticationService.register(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(UserExistsException.class)
                    .hasMessageContaining("Phone number already in use");
        }

        // Then
        then(userRepository).should().findByEmail(req.email());
        then(userRepository).should().findByUsername(req.username());
        then(userRepository).should().findByPhoneNumber(req.phoneNumber());
        then(userRepository).shouldHaveNoMoreInteractions();
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

    @Test
    void registerAdmin_ExistingEmail_shouldThrowUserExistsException() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(req.email()))
                .willReturn(Optional.of(new User()));

        // When
        try {
            authenticationService.registerAdmin(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(UserExistsException.class)
                    .hasMessageContaining("Email already in use");
        }

        // Then
        then(userRepository).should().findByEmail(req.email());
        then(userRepository).shouldHaveNoMoreInteractions();
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

    @Test
    void registerAdmin_ExistingUsername_ShouldThrowUserExistsException() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(req.email()))
                .willReturn(Optional.empty());
        given(userRepository.findByUsername(req.username()))
                .willReturn(Optional.of(new User()));

        // When
        try {
            authenticationService.registerAdmin(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(UserExistsException.class)
                    .hasMessageContaining("Username already in use");
        }

        // Then
        then(userRepository).should().findByEmail(req.email());
        then(userRepository).should().findByUsername(req.username());
        then(userRepository).shouldHaveNoMoreInteractions();
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

    @Test
    void registerAdmin_ExistingPhoneNumber_shouldThrowUserExistsException() {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(userRepository.findByEmail(req.email()))
                .willReturn(Optional.empty());
        given(userRepository.findByUsername(req.username()))
                .willReturn(Optional.empty());
        given(userRepository.findByPhoneNumber(req.phoneNumber()))
                .willReturn(Optional.of(new User()));

        // When
        try {
            authenticationService.registerAdmin(req);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(UserExistsException.class)
                    .hasMessageContaining("Phone number already in use");
        }

        // Then
        then(userRepository).should().findByEmail(req.email());
        then(userRepository).should().findByUsername(req.username());
        then(userRepository).should().findByPhoneNumber(req.phoneNumber());
        then(userRepository).shouldHaveNoMoreInteractions();
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

    @Test
    void login_ValidRequest_ShouldReturnAuthenticationResponse() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        AuthenticationRequest req = AuthenticationRequestFixtures.generateUserRequest();
        Authentication authentication = mock(Authentication.class);

        given(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .willReturn(authentication);
        given(authentication.getPrincipal())
                .willReturn(user);
        given(jwtService.generateToken(any(UserDetails.class)))
                .willReturn("jwtToken");

        // When
        AuthenticationResponse response = authenticationService.login(req);

        // Then
        then(authenticationManager).should().authenticate(any(UsernamePasswordAuthenticationToken.class));
        then(userRepository).shouldHaveNoInteractions();
        then(jwtService).should().generateToken(any(User.class));

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwtToken");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(3600L);
    }

    @Test
    void login_InvalidEmailOrPassword_shouldThrowUserExistsException() {
        // Given
        AuthenticationRequest authenticationRequest = AuthenticationRequestFixtures.generateUserRequest();

        given(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .willThrow(new RuntimeException());

        // When
        try {
            authenticationService.login(authenticationRequest);
        } catch (Exception e) {
            assertThat(e).isInstanceOf(RuntimeException.class);
        }

        // Then
        then(authenticationManager).should().authenticate(any(UsernamePasswordAuthenticationToken.class));
        then(userRepository).shouldHaveNoMoreInteractions();
        then(jwtService).shouldHaveNoInteractions();
    }

}
