package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Role;
import com.infinum.technical.marketplace.model.User;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        String accountStatus,
        LocalDateTime createdAt,
        Role role,
        String phoneNumber) {
    public UserResponse(User user) {
        this(
                user.getId(),
                user.getActualUsername(),
                user.getEmail(),
                user.getAccountStatus() ? "active" : "inactive",
                user.getCreatedAt(),
                user.getRole(),
                user.getPhoneNumber()
        );
    }
}
