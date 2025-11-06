package com.infinum.technical.marketplace.service.specification;

import com.infinum.technical.marketplace.model.Category;
import com.infinum.technical.marketplace.model.CategoryStatus;
import org.springframework.data.jpa.domain.Specification;

public class CategorySpecification {
    private CategorySpecification() {
    }

    public static Specification<Category> hasStatus(CategoryStatus status) {
        return (root, _, criteriaBuilder) -> {
            if (status == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("status"), status);
        };
    }

    public static Specification<Category> nameContains(String name) {
        return (root, _, criteriaBuilder) -> {
            if (name == null || name.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String nameLike = "%" + name.toLowerCase() + "%";
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), nameLike);
        };
    }
}
