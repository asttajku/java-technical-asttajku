package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Condition;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class AdUpdateRequestFixtures {

    public static AdUpdateRequest generateValidAdUpdateRequest(UUID categoryId) {
        return new AdUpdateRequest(
                "Now used iPhone 14",
                "Opened box",
                categoryId,
                Condition.USED,
                new BigDecimal("499.99"),
                "",
                "+385912345678",
                List.of()
        );
    }

    public static AdUpdateRequest generateAdUpdateRequestWithImagesToDelete(UUID categoryId, String s3Key) {
        return new AdUpdateRequest(
                "Now used iPhone 14",
                "Opened box",
                categoryId,
                Condition.USED,
                new BigDecimal("499.99"),
                "",
                "+385912345678",
                List.of(s3Key)
        );
    }
}
