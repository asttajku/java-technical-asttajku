package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.CategoryStatus;

public class CategoryRequestFixtures {
    public static CategoryRequest generateElectronicsCategoryRequest() {
        return new CategoryRequest("Electronics");
    }

    public static CategoryRequest generateBooksCategoryRequest() {
        return new CategoryRequest("Books");
    }

    public static CategoryRequest generateInvalidCategoryRequest() {
        return new CategoryRequest("");
    }

    public static CategoryStatusRequest generateActivateStatusRequest() {
        return new CategoryStatusRequest(CategoryStatus.ACTIVE);
    }

    public static CategoryStatusRequest generateDeactivateStatusRequest() {
        return new CategoryStatusRequest(CategoryStatus.INACTIVE);
    }
}
