package com.infinum.technical.marketplace.controller.dto;

public class RegisterRequestFixtures {

    public static RegisterRequest generateUserRequest() {
        return new RegisterRequest(
                "user123",
                "user@example.com",
                "StrongPwd!23",
                "+38598371372"
        );
    }

    public static RegisterRequest generateDuplicateEmailRequest() {
        return new RegisterRequest(
                "user456",
                "user@example.com",
                "StrongPwd!23",
                "+38598371374"
        );
    }

    public static RegisterRequest generateDuplicateUsernameRequest() {
        return new RegisterRequest(
                "user123",
                "user123@example.com",
                "StrongPwd!23",
                "+38598371375"
        );
    }

    public static RegisterRequest generateDuplicatePhoneNumberRequest() {
        return new RegisterRequest(
                "user789",
                "user789@example.com",
                "StrongPwd!23",
                "+38598371372"
        );
    }

    public static RegisterRequest generateAdminRequest() {
        return new RegisterRequest(
                "newadmin",
                "newadmin@admin.com",
                "5SPzYrX2!",
                "+38598371370"
        );
    }

    public static RegisterRequest generateBlankUsernameRequest() {
        return new RegisterRequest(
                "",
                "user@example.com",
                "StrongPwd!23",
                "+38598371372"
        );
    }

    public static RegisterRequest generateInvalidEmailRequest() {
        return new RegisterRequest(
                "user123",
                "invalid-email",
                "StrongPwd!23",
                "+38598371372"
        );
    }

    public static RegisterRequest generateWeakPasswordRequest() {
        return new RegisterRequest(
                "user123",
                "user@example.com",
                "weak",
                "+38598371372"
        );
    }

    public static RegisterRequest generateWrongPhoneNumberRequest() {
        return new RegisterRequest(
                "user123",
                "invalid-email",
                "StrongPwd!23",
                "098371372"
        );
    }
}
