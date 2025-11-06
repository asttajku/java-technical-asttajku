package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Category;

public class CategoryResponseFixtures {
    public static CategoryResponse returnCategoryResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getStatus().name()
        );
    }
}
