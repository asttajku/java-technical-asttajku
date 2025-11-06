package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Advertisement;
import com.infinum.technical.marketplace.model.Condition;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AdSearchResponse(
        UUID id,
        String title,
        List<ImageResponse> images,
        BigDecimal price,
        String category,
        Condition condition
) {
    public AdSearchResponse(Advertisement advertisement, List<ImageResponse> images) {
        this(
                advertisement.getId(),
                advertisement.getTitle(),
                images,
                advertisement.getPrice(),
                advertisement.getCategory().getName(),
                advertisement.getCondition()
        );
    }
}
