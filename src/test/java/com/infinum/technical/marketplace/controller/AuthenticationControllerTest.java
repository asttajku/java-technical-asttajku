package com.infinum.technical.marketplace.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infinum.technical.marketplace.config.JsonAccessDeniedHandler;
import com.infinum.technical.marketplace.config.JsonAuthenticationEntryPoint;
import com.infinum.technical.marketplace.config.JwtAuthenticationFilter;
import com.infinum.technical.marketplace.config.SecurityConfig;
import com.infinum.technical.marketplace.controller.dto.AuthenticationRequest;
import com.infinum.technical.marketplace.controller.dto.AuthenticationResponse;
import com.infinum.technical.marketplace.controller.dto.RegisterRequest;
import com.infinum.technical.marketplace.exception.UserExistsException;
import com.infinum.technical.marketplace.controller.dto.AuthenticationRequestFixtures;
import com.infinum.technical.marketplace.controller.dto.AuthenticationResponseFixtures;
import com.infinum.technical.marketplace.controller.dto.RegisterRequestFixtures;
import com.infinum.technical.marketplace.service.AuthenticationService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;


@WebMvcTest(AuthenticationController.class)
@Import(SecurityConfig.class)
class AuthenticationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthenticationService authenticationService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JsonAccessDeniedHandler jsonAccessDeniedHandler;

    @MockitoBean
    private JsonAuthenticationEntryPoint jsonAuthenticationEntryPoint;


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
    void register_ValidRequest_ShouldReturnOkWithToken() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();
        AuthenticationResponse authResponse = AuthenticationResponseFixtures.generateAuthenticationResponse();

        given(authenticationService.register(any(RegisterRequest.class)))
                .willReturn(authResponse);

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(authResponse.getToken()));

        // Then
        then(authenticationService).should().register(any(RegisterRequest.class));
    }

    @Test
    void register_InvalidUsername_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateBlankUsernameRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    void register_InvalidEmail_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateInvalidEmailRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    void register_InvalidPassword_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateWeakPasswordRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    void register_InvalidPhoneNumber_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateWrongPhoneNumberRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    void register_DuplicateEmail_ShouldReturnConflict() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(authenticationService.register(any(RegisterRequest.class)))
                .willThrow(new UserExistsException("Email already in use"));

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Email already in use"));

        // Then
        then(authenticationService).should().register(any(RegisterRequest.class));
    }

    @Test
    void register_DuplicatePhoneNumber_ShouldReturnConflict() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(authenticationService.register(any(RegisterRequest.class)))
                .willThrow(new UserExistsException("Phone number already in use"));

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Phone number already in use"));

        // Then
        then(authenticationService).should().register(any(RegisterRequest.class));
    }

    @Test
    void register_DuplicateUsername_ShouldReturnConflict() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(authenticationService.register(any(RegisterRequest.class)))
                .willThrow(new UserExistsException("Username already in use"));

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Username already in use"));

        // Then
        then(authenticationService).should().register(any(RegisterRequest.class));
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_ValidRequest_ShouldReturnOkWithToken() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();
        AuthenticationResponse res = AuthenticationResponseFixtures.generateAuthenticationResponse();

        given(authenticationService.registerAdmin(any(RegisterRequest.class)))
                .willReturn(res);

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(res.getToken()));

        // Then
        then(authenticationService).should().registerAdmin(any(RegisterRequest.class));
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_InvalidUsername_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateBlankUsernameRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_InvalidEmail_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateInvalidEmailRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Validation failed for one or more fields"));

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_InvalidPassword_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateWeakPasswordRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Validation failed for one or more fields"));

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_InvalidPhoneNumber_ShouldReturnBadRequest() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateWrongPhoneNumberRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Validation failed for one or more fields"));

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_DuplicateEmail_ShouldReturnConflict() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(authenticationService.registerAdmin(any(RegisterRequest.class)))
                .willThrow(new UserExistsException("Email already in use"));

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());

        // Then
        then(authenticationService).should().registerAdmin(any(RegisterRequest.class));
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN"})
    void registerAdmin_DuplicatePhoneNumber_ShouldReturnConflict() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        given(authenticationService.registerAdmin(any(RegisterRequest.class)))
                .willThrow(new UserExistsException("Phone number already in use"));

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());

        // Then
        then(authenticationService).should().registerAdmin(any(RegisterRequest.class));
    }

    @Test
    @WithMockUser(authorities = {"ADMIN"})
    void registerAdmin_UnauthorizedRole_ShouldReturnForbidden() throws Exception {
        // Given
        RegisterRequest req = RegisterRequestFixtures.generateUserRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/register/admin")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN", "ADMIN", "USER"})
    void login_ValidRequest_ShouldReturnOkWithToken() throws Exception {
        // Given
        AuthenticationRequest req = AuthenticationRequestFixtures.generateSuperAdminRequest();
        AuthenticationResponse res = AuthenticationResponseFixtures.generateAuthenticationResponse();

        given(authenticationService.login(any(AuthenticationRequest.class)))
                .willReturn(res);

        // When
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(res.getToken()));

        // Then
        then(authenticationService).should().login(any(AuthenticationRequest.class));
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN", "ADMIN", "USER"})
    void login_InvalidEmail_ShouldReturnBadRequest() throws Exception {
        // Given
        AuthenticationRequest req = AuthenticationRequestFixtures.generateInvalidEmailRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    @WithMockUser(authorities = {"SUPER_ADMIN", "ADMIN", "USER"})
    void login_InvalidPassword_ShouldReturnBadRequest() throws Exception {
        // Given
        AuthenticationRequest req = AuthenticationRequestFixtures.generateWeakPasswordRequest();

        // When
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        // Then
        then(authenticationService).shouldHaveNoInteractions();
    }

    @Test
    void login_AuthenticationFailure_ShouldReturnUnauthorized() throws Exception {
        // Given
        AuthenticationRequest req = AuthenticationRequestFixtures.generateWrongPassword();

        given(authenticationService.login(any(AuthenticationRequest.class)))
                .willThrow(new AuthenticationException("Invalid email or password") {
                });

        // When
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));

        // Then
        then(authenticationService).should().login(any(AuthenticationRequest.class));
    }
}
