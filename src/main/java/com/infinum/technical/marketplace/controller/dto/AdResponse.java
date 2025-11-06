package com.infinum.technical.marketplace.controller.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.infinum.technical.marketplace.model.AdStatus;
import com.infinum.technical.marketplace.model.Advertisement;
import com.infinum.technical.marketplace.model.Condition;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdResponse(
        String title,
        String description,
        List<ImageResponse> images,
        BigDecimal price,
        String category,
        Condition condition,
        ContactInfo contactInfo,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime expiresAt
) {
    public AdResponse(Advertisement advertisement, List<ImageResponse> imageResponses) {
        this(
                advertisement.getTitle(),
                advertisement.getDescription(),
                imageResponses,
                advertisement.getPrice(),
                advertisement.getCategory().getName(),
                advertisement.getCondition(),
                new ContactInfo(advertisement.getContactEmail(), advertisement.getContactPhone()),
                advertisement.getAdStatus() == AdStatus.EXPIRED ? advertisement.getExpiresAt() : null
        );
    }
}
