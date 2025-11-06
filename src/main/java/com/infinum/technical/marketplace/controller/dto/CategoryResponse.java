package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Category;

import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String status
) {
    public CategoryResponse(Category category) {
        this(
                category.getId(),
                category.getName(),
                category.getStatus().name()
        );
    }
}
