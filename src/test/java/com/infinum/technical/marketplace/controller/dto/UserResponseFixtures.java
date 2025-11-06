package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.User;

public class UserResponseFixtures {
    public static UserResponse returnUserResponse(User user) {
        return new UserResponse(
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
