package com.infinum.technical.marketplace.model;

public class CategoryFixtures {
    public static Category generateElectronicsCategory() {
        return new Category("Electronics");
    }

    public static Category generateBooksCategory() {
        return new Category("Books");
    }

    public static Category generateCarsCategory() {
        return new Category("Cars");
    }
}
