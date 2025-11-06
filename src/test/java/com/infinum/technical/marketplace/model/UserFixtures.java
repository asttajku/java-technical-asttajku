package com.infinum.technical.marketplace.model;

import org.springframework.security.crypto.password.PasswordEncoder;

public class UserFixtures {
    public static User generateUser123(PasswordEncoder passwordEncoder) {
        return new User(
                "user123",
                "user@example.com",
                passwordEncoder.encode("StrongPwd!23"),
                Role.USER,
                "+38598371372"
        );
    }

    public static User generateUser321(PasswordEncoder passwordEncoder) {
        return new User(
                "user321",
                "user321@example.com",
                passwordEncoder.encode("StrongPwd!23"),
                Role.USER,
                "+38527364859"
        );
    }

    public static User generateSuperAdminUser(PasswordEncoder passwordEncoder) {
        return new User(
                "superadmin",
                "superadmin@admin.com",
                passwordEncoder.encode("StrongPwd!23"),
                Role.SUPER_ADMIN,
                "+385123456789"
        );
    }

    public static User generateAdminUser(PasswordEncoder passwordEncoder) {
        return new User(
                "admin",
                "admin@admin.com",
                passwordEncoder.encode("StrongPwd!23"),
                Role.ADMIN,
                "+385987654321"
        );
    }
}
