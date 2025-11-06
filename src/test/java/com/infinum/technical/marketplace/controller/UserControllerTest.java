package com.infinum.technical.marketplace.controller;

import com.infinum.technical.marketplace.config.*;
import com.infinum.technical.marketplace.controller.dto.AdResponse;
import com.infinum.technical.marketplace.controller.dto.AdResponseFixtures;
import com.infinum.technical.marketplace.controller.dto.UserResponse;
import com.infinum.technical.marketplace.controller.dto.UserResponseFixtures;
import com.infinum.technical.marketplace.model.*;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.AdService;
import com.infinum.technical.marketplace.service.UserService;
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
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, ApplicationConfig.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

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
    void getCurrentUserData_ValidArguments_ShouldReturnOkAndUserResponse() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        given(userService.getUserData(any(UUID.class))).willReturn(Optional.of(userResponse));

        // When
        mockMvc.perform(get("/api/v1/users/me")
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Then
        then(userService).should().getUserData(any(UUID.class));
    }

    @Test
    void getCurrentUserData_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        // When
        mockMvc.perform(get("/api/v1/users/me")
                        .with(anonymous())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // Then
        then(userService).shouldHaveNoInteractions();
    }

    @Test
    void getAllUsers_WithNoFilters_ShouldReturnPaginatedUsers() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(null), eq(null), any(Pageable.class)))
                .willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(null), eq(null), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithSearchParameter_ShouldReturnFilteredUsers() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        String searchTerm = "user";
        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(searchTerm), eq(null), any(Pageable.class)))
                .willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .param("search", searchTerm)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(searchTerm), eq(null), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithActiveFilterTrue_ShouldReturnActiveUsers() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(null), eq(true), any(Pageable.class))).willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .param("active", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(null), eq(true), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithActiveFilterFalse_ShouldReturnInactiveUsers() throws Exception {
        // Given
        UUID id = UUID.randomUUID();
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setId(id);
        user.setAccountStatus(false);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("ADMIN"))
                );

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(null), eq(false), any(Pageable.class))).willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .param("active", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(null), eq(false), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithSearchAndActiveFilter_ShouldApplyBothFilters() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        String searchTerm = "user";
        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(searchTerm), eq(true), any(Pageable.class)))
                .willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .param("search", searchTerm)
                        .param("active", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(searchTerm), eq(true), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithPageAndSizeParameters_ShouldReturnPaginatedUsers() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(1, 10), users.size());

        given(userService.getAllUsers(eq(null), eq(null), any(Pageable.class)))
                .willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .param("page", "2")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(null), eq(null), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithSortParameter_ShouldReturnSortedUsers() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(null), eq(null), any(Pageable.class)))
                .willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                        .param("sort", "username,asc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("user123"));

        // Then
        then(userService).should().getAllUsers(eq(null), eq(null), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithNoResults_ShouldReturnEmptyPage() throws Exception {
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

        given(userService.getAllUsers(eq(null), eq(null), any(Pageable.class)))
                .willReturn(Page.empty());

        // When
        mockMvc.perform(get("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(authentication(auth))
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        // Then
        then(userService).should().getAllUsers(eq(null), eq(null), any(Pageable.class));
    }

    @Test
    void getAllUsers_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        // When
        mockMvc.perform(get("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // Then
        then(userService).shouldHaveNoInteractions();
    }

    @Test
    void getAllUsers_WithNonAdminUser_ShouldReturnForbidden() throws Exception {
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

        UserResponse userResponse = UserResponseFixtures.returnUserResponse(user);

        List<UserResponse> users = List.of(userResponse);
        Page<UserResponse> userPage = new PageImpl<>(users, PageRequest.of(0, 20), users.size());

        given(userService.getAllUsers(eq(null), eq(null), any(Pageable.class))).willReturn(userPage);

        // When
        mockMvc.perform(get("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .with(authentication(auth))
        ).andExpect(status().isForbidden());

        // Then
        then(userService).shouldHaveNoInteractions();
    }

    @Test
    void getCurrentUserAds_NoFilters_ShouldReturnAllAds() throws Exception {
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
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad1 = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement ad2 = AdFixtures.generateNewBMWAd(user, category, images);
        ad2.setAdStatus(AdStatus.EXPIRED);

        List<AdResponse> adResponsesList = List.of(
                AdResponseFixtures.generateAdResponseFromAd(ad1),
                AdResponseFixtures.generateAdResponseFromAd(ad2)
        );

        Page<AdResponse> adResponsesPage = new PageImpl<>(
                adResponsesList,
                PageRequest.of(0, 20),
                adResponsesList.size());


        given(adService.getAdsByUserId(eq(userId), isNull(), any(Pageable.class)))
                .willReturn(adResponsesPage);

        // When
        mockMvc.perform(get("/api/v1/users/me/ads")
                        .with(authentication(auth))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(adResponsesList.size()))
                .andExpect(jsonPath("$.content[0].title").value(ad1.getTitle()))
                .andExpect(jsonPath("$.content[1].title").value(ad2.getTitle()))
                .andExpect(jsonPath("$.totalElements").value(2));

        // Then
        then(adService).should().getAdsByUserId(eq(userId), isNull(), any(Pageable.class));
    }

    @Test
    void getCurrentUserAds_WithActiveStatus_ShouldReturnOnlyActiveAds() throws Exception {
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
        Category category = CategoryFixtures.generateElectronicsCategory();
        category.setId(categoryId);

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad1 = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement ad2 = AdFixtures.generateNewBMWAd(user, category, images);
        ad2.setAdStatus(AdStatus.EXPIRED);

        List<AdResponse> adResponsesList = List.of(
                AdResponseFixtures.generateAdResponseFromAd(ad1)
        );

        Page<AdResponse> adResponsesPage = new PageImpl<>(
                adResponsesList,
                PageRequest.of(0, 20),
                adResponsesList.size());


        given(adService.getAdsByUserId(eq(userId), eq(AdStatus.ACTIVE), any(Pageable.class)))
                .willReturn(adResponsesPage);

        // When
        mockMvc.perform(get("/api/v1/users/me/ads")
                        .with(authentication(auth))
                        .param("status", "ACTIVE")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(adResponsesList.size()))
                .andExpect(jsonPath("$.content[0].title").value(ad1.getTitle()))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Then
        then(adService).should().getAdsByUserId(eq(userId), eq(AdStatus.ACTIVE), any(Pageable.class));
    }

    @Test
    void getCurrentUserAds_WithoutAuthentication_ReturnsUnauthorized() throws Exception {
        // When
        mockMvc.perform(get("/api/v1/users/me/ads")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // Then
        then(adService).shouldHaveNoInteractions();
    }

    @Test
    void getCurrentUserAds_WithInvalidStatusEnum_ReturnsBadRequest() throws Exception {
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

        // When
        mockMvc.perform(get("/api/v1/users/me/ads")
                        .with(authentication(auth))
                        .param("status", "INVALID_STATUS")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        // Then
        then(adService).shouldHaveNoInteractions();
    }
}
