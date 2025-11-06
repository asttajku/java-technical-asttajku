package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Condition;

import java.math.BigDecimal;
import java.util.UUID;

public class AdRequestFixtures {

    public static AdRequest generateValidAdRequest(UUID categoryId) {
        return new AdRequest(
                "Brand New iPhone 14",
                "Latest model, unopened box",
                categoryId,
                Condition.USED,
                new BigDecimal("999.99"),
                "seller@example.com",
                "+385912345678"
        );
    }

    public static AdRequest generateAdRequestWithBlankTitle(UUID categoryId) {
        return new AdRequest(
                "",
                "Latest model, unopened box",
                categoryId,
                Condition.NEW,
                new BigDecimal("999.99"),
                "seller@example.com",
                "+385912345678"
        );
    }

    public static AdRequest generateAdRequestWithBlankEmail(UUID categoryId) {
        return new AdRequest(
                "Brand New iPhone 14",
                "Latest model, unopened box",
                categoryId,
                Condition.NEW,
                new BigDecimal("999.99"),
                "",
                "+385912345678"
        );
    }

    public static AdRequest generateAdRequestWithBlankPhone(UUID categoryId) {
        return new AdRequest(
                "Brand New iPhone 14",
                "Latest model, unopened box",
                categoryId,
                Condition.NEW,
                new BigDecimal("999.99"),
                "seller@example.com",
                ""
        );
    }

    public static AdRequest generateAdRequestWithBlankContacts(UUID categoryId) {
        return new AdRequest(
                "Brand New iPhone 14",
                "Latest model, unopened box",
                categoryId,
                Condition.NEW,
                new BigDecimal("999.99"),
                "",
                ""
        );
    }

    public static AdRequest generateAdRequestWithNegativePrice(UUID categoryId) {
        return new AdRequest(
                "Brand New iPhone 14",
                "Latest model, unopened box",
                categoryId,
                Condition.NEW,
                new BigDecimal("-100.00"),
                "seller@example.com",
                "+385912345678"
        );
    }

    public static AdRequest generateAdRequestWithShortTitle(UUID categoryId) {
        return new AdRequest(
                "AB",
                "Latest model, unopened box",
                categoryId,
                Condition.NEW,
                new BigDecimal("999.99"),
                "seller@example.com",
                "+385912345678"
        );
    }

    public static AdRequest generateAdRequestWithNullCategoryId() {
        return new AdRequest(
                "Brand New iPhone 14",
                "Latest model, unopened box",
                null,
                Condition.NEW,
                new BigDecimal("999.99"),
                "seller@example.com",
                "+385912345678"
        );
    }
}
