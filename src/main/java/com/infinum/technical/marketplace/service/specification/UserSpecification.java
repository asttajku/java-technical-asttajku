package com.infinum.technical.marketplace.service.specification;

import com.infinum.technical.marketplace.model.User;
import org.springframework.data.jpa.domain.Specification;

public class UserSpecification {
    private UserSpecification() {
    }

    public static Specification<User> likeSearch(String search) {
        return (root, _, cb) -> {
            if (search == null || search.isEmpty()) {
                return cb.conjunction();
            }
            String searchLike = "%" + search.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("username")), searchLike),
                    cb.like(cb.lower(root.get("email")), searchLike)
            );
        };
    }

    public static Specification<User> status(Boolean accountStatus) {
        return (root, _, cb) -> {
            if (accountStatus == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("accountStatus"), accountStatus);
        };
    }
}
