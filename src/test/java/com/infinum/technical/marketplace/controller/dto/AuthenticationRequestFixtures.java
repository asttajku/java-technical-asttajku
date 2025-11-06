package com.infinum.technical.marketplace.controller.dto;

public class AuthenticationRequestFixtures {

    public static AuthenticationRequest generateUserRequest() {
        return new AuthenticationRequest("user@example.com", "StrongPwd!23");
    }

    public static AuthenticationRequest generateSuperAdminRequest() {
        return new AuthenticationRequest(
                "superadmin@admin.com",
                "StrongPwd!23");
    }

    public static AuthenticationRequest generateAdminRequest() {
        return new AuthenticationRequest(
                "admin@admin.com",
                "StrongPwd!23");
    }

    public static AuthenticationRequest generateWrongPassword() {
        return new AuthenticationRequest("user@example.com", "NotPassPwd!23");
    }

    public static AuthenticationRequest generateInvalidEmailRequest() {
        return new AuthenticationRequest("invalid-email", "StrongPwd!23");
    }

    public static AuthenticationRequest generateWeakPasswordRequest() {
        return new AuthenticationRequest("user@example.com", "weak");
    }

}
