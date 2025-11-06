package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Condition;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AdUpdateRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 120, message = "Title must be between 5 and 120 characters")
        String title,

        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Category ID is required")
        UUID categoryId,

        @NotNull(message = "Condition is required")
        Condition condition,

        @NotNull(message = "Price is required")
        @PositiveOrZero(message = "Price must be zero or positive")
        BigDecimal price,

        @Email(message = "Invalid email format")
        @Size(max = 255)
        String contactEmail,

        @Size(max = 50)
        @Pattern(
                regexp = "^\\+[1-9]\\d{1,14}$",
                message = "Phone number must be in format (e.g., +385912345678)"
        )
        String contactPhone,

        List<String> imagesToDelete
) {
    public AdUpdateRequest {
        if (contactEmail == null && contactPhone == null) {
            throw new IllegalArgumentException("At least one contact method (email or phone) must be provided");
        }

        if (imagesToDelete == null) {
            imagesToDelete = List.of();
        }
    }
}
