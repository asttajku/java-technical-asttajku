package com.infinum.technical.marketplace.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AdFixtures {

    public static Advertisement generateUsedElectronicsAd(User user, Category category, List<Image> images) {
        Advertisement ad = new Advertisement(
                "Used Laptop for Sale",
                "A well-maintained used laptop with 16GB RAM and 512GB SSD.",
                category,
                Condition.USED,
                new BigDecimal("750.00"),
                "seller@example.com",
                "+1234567890",
                images,
                user
        );
        ad.setCreatedAt(LocalDateTime.now());
        ad.setExpiresAt(LocalDateTime.now().plusDays(30));
        return ad;
    }

    public static Advertisement generateNewBMWAd(User user, Category category, List<Image> images) {
        Advertisement ad = new Advertisement(
                "Brand New BMW for Sale",
                "A brand new BMW with all the latest features and technology.",
                category,
                Condition.NEW,
                new BigDecimal("55000.00"),
                "seller@example.com",
                "+385987654321",
                images,
                user
        );
        ad.setExpiresAt(LocalDateTime.now().plusDays(30));
        return ad;
    }

}
