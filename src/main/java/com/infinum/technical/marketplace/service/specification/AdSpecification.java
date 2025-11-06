package com.infinum.technical.marketplace.service.specification;

import com.infinum.technical.marketplace.model.AdStatus;
import com.infinum.technical.marketplace.model.Advertisement;
import com.infinum.technical.marketplace.model.Condition;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class AdSpecification {

    private AdSpecification() {
    }

    public static Specification<Advertisement> isActive() {
        return (root, _, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("adStatus"), AdStatus.ACTIVE);
    }

    public static Specification<Advertisement> isNotExpired() {
        return (root, _, criteriaBuilder) ->
                criteriaBuilder.greaterThan(root.get("expiresAt"), LocalDateTime.now());
    }

    public static Specification<Advertisement> hasTitleLike(String title) {
        return (root, _, criteriaBuilder) -> {
            if (title == null || title.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String titleLike = "%" + title.toLowerCase() + "%";
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), titleLike);
        };
    }

    public static Specification<Advertisement> hasCategoryId(UUID categoryId) {
        return (root, _, criteriaBuilder) -> {
            if (categoryId == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("category").get("id"), categoryId);
        };
    }

    public static Specification<Advertisement> hasCondition(Condition condition) {
        return (root, _, criteriaBuilder) -> {
            if (condition == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("condition"), condition);
        };
    }

    public static Specification<Advertisement> hasPriceBetween(BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, _, criteriaBuilder) -> {
            if (minPrice == null && maxPrice == null) {
                return criteriaBuilder.conjunction();
            } else if (minPrice != null && maxPrice != null) {
                return criteriaBuilder.between(root.get("price"), minPrice, maxPrice);
            } else if (minPrice != null) {
                return criteriaBuilder.greaterThanOrEqualTo(root.get("price"), minPrice);
            } else {
                return criteriaBuilder.lessThanOrEqualTo(root.get("price"), maxPrice);
            }
        };
    }

    public static Specification<Advertisement> fetchImages() {
        return (root, query, criteriaBuilder) -> {
            if (query != null && query.getResultType() != Long.class) {
                root.fetch("images", JoinType.LEFT);
                query.distinct(true);
            }
            return criteriaBuilder.conjunction();
        };
    }

    public static Specification<Advertisement> hasUserId(UUID userId) {
        return (root, _, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("user").get("id"), userId);
    }

    public static Specification<Advertisement> hasStatus(AdStatus status) {
        return (root, _, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("adStatus"), status);
    }
}
