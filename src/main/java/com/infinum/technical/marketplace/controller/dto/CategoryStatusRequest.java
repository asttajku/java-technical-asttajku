package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.CategoryStatus;
import jakarta.validation.constraints.NotNull;

public record CategoryStatusRequest(
        @NotNull CategoryStatus active
) {
}
