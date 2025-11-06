package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.ChangePasswordRequest;
import com.infinum.technical.marketplace.controller.dto.UserResponse;
import com.infinum.technical.marketplace.exception.BadPasswordRequestException;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.specification.UserSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {
    private final UserRepository userRepository;
    private static final Set<String> ALLOWED_SORT_FIELD = Set.of("createdAt", "username", "email");
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<UserResponse> getUserData(UUID id) {
        return userRepository.findById(id).map(UserResponse::new);
    }

    public Page<UserResponse> getAllUsers(String search, Boolean active, Pageable pageable) {
        Specification<User> spec = UserSpecification.likeSearch(search)
                .and(UserSpecification.status(active));
        Pageable safePageable = sanitizePageable(pageable);
        return userRepository.findAll(spec, safePageable).map(UserResponse::new);
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Page size exceeds the maximum limit of 100");
        }

        if (pageable.getSort().isUnsorted()) {
            return PageRequest.of(
                    pageable.getPageNumber(),
                    pageable.getPageSize(),
                    Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        Sort sanitizedSort = Sort.unsorted();
        for (Sort.Order order : pageable.getSort()) {
            if (ALLOWED_SORT_FIELD.contains(order.getProperty())) {
                sanitizedSort = sanitizedSort.and(Sort.by(order.getDirection(), order.getProperty()));
            }
        }

        if (sanitizedSort.isUnsorted()) {
            sanitizedSort = Sort.by(Sort.Direction.DESC, "createdAt");
        }


        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sanitizedSort);
    }

    public void changePassword(UUID id, ChangePasswordRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BadPasswordRequestException("Current password is incorrect");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadPasswordRequestException("New password and confirmation do not match");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadPasswordRequestException("New password must be different from the old password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
}
