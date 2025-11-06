package com.infinum.technical.marketplace.controller.dto;

public class AuthenticationResponse {
    private final String token;
    private static final String TOKEN_TYPE = "Bearer";
    private static final Long EXPIRES_IN = 3600L;

    public AuthenticationResponse(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return TOKEN_TYPE;
    }

    public Long getExpiresIn() {
        return EXPIRES_IN;
    }
}
