package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.UserResponse;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.model.UserFixtures;
import com.infinum.technical.marketplace.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserService userService;

    @Test
    void getUserData_WhenUserExists_ShouldReturnUserResponse() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));

        // When
        Optional<UserResponse> result = userService.getUserData(user.getId());

        // Then
        then(userRepository).should().findById(user.getId());

        assertThat(result).isPresent();
        assertThat(result.get().username()).isEqualTo(user.getActualUsername());
    }

    @Test
    void getUserData_WhenUserDoesNotExist_ShouldReturnEmpty() {
        // Given
        UUID nonExistentUserId = UUID.randomUUID();

        given(userRepository.findById(nonExistentUserId)).willReturn(java.util.Optional.empty());

        // When
        Optional<UserResponse> result = userService.getUserData(nonExistentUserId);

        // Then
        then(userRepository).should().findById(nonExistentUserId);

        assertThat(result).isNotPresent();
    }

    @Test
    void getAllUsers_WithSearchTerm_ShouldReturnFilteredUsers() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        String searchTerm = "user";
        Pageable pageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(searchTerm, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotNull();
        assertThat(result.getContent().getFirst().username()).isEqualTo(user.getActualUsername());
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getAllUsers_WithoutSearchTerm_ShouldReturnAllUsers() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Pageable pageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(null, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotNull();
    }

    @Test
    void getAllUsers_WithBlankSearch_ShouldIgnoreSearch() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        String blankSearch = "   ";
        Pageable pageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(blankSearch, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotNull();
    }

    @Test
    void getAllUsers_WithActiveFilterTrue_ShouldReturnActiveUsers() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Boolean active = true;
        Pageable pageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(null, active, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotNull();
        assertThat(result.getContent().getFirst().accountStatus()).isEqualTo("active");
    }

    @Test
    void getAllUsers_WithActiveFilterFalse_ShouldReturnInactiveUsers() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        user.setAccountStatus(false);
        Boolean activeFilter = false;
        Pageable pageable = PageRequest.of(0, 20);

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        // When
        Page<UserResponse> result = userService.getAllUsers(null, activeFilter, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isEmpty();
    }

    @Test
    void getAllUsers_WithSearchAndActiveFilter_ShouldApplyBothFilters() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        String search = "johndoe";
        Boolean active = true;
        Pageable pageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class)))
                .willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(search, active, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotEmpty();
        assertThat(result.getContent().getFirst().username()).isEqualTo("user123");
        assertThat(result.getContent().getFirst().accountStatus()).isEqualTo("active");
    }

    @Test
    void getAllUsers_WithNoMatchingUsers_ShouldReturnEmptyPage() {
        // Given
        String search = "nonexistentuser";
        Boolean active = true;
        Pageable pageable = PageRequest.of(0, 20);

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        // When
        Page<UserResponse> result = userService.getAllUsers(search, active, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isEmpty();
    }

    @Test
    void getAllUsers_WithPageZero_ShouldReturnFirstPage() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Pageable pageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, 100);

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(null, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotNull();
        assertThat(result.getTotalPages()).isEqualTo(5);
        assertThat(result.getTotalElements()).isEqualTo(100);
    }

    @Test
    void getAllUsers_WithUnsortedPageable_ShouldApplyDefaultSort() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Pageable unsortedPageable = PageRequest.of(0, 20);
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, unsortedPageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(null, null, unsortedPageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotEmpty();
    }

    @Test
    void getAllUsers_WithAllowedSortField_ShouldApplySort() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "username"));
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(null, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotEmpty();
    }

    @Test
    void getAllUsers_WithDisallowedSortField_ShouldIgnoreSort() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "phoneNumber"));
        List<User> users = List.of(user);
        Page<User> userPage = new PageImpl<>(users, pageable, users.size());

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class))).willReturn(userPage);

        // When
        Page<UserResponse> result = userService.getAllUsers(null, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isNotEmpty();
    }

    @Test
    void getAllUsers_WithEmptyRepository_ShouldReturnEmptyPage() {
        // Given
        Pageable pageable = PageRequest.of(0, 20);

        given(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        // When
        Page<UserResponse> result = userService.getAllUsers(null, null, pageable);

        // Then
        then(userRepository).should().findAll(ArgumentMatchers.<Specification<User>>any(), any(Pageable.class));

        assertThat(result).isEmpty();
    }

    @Test
    void getAllUsers_WithExcessivePageSize_ShouldThrowException() {
        // Given
        Pageable pageable = PageRequest.of(0, 200);

        // When / Then
        assertThatThrownBy(() -> userService.getAllUsers(null, null, pageable))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Page size exceeds the maximum limit of 100");
    }
}
