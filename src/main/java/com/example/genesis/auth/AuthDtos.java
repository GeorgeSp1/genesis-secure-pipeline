package com.example.genesis.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request/response payloads for the auth endpoints, with input validation. */
public final class AuthDtos {

    private AuthDtos() { }

    public record RegisterRequest(
            @NotBlank
            @Pattern(regexp = "^[A-Za-z0-9_.-]{3,32}$",
                     message = "username must be 3-32 chars: letters, digits, . _ -")
            String username,

            @NotBlank
            @Size(min = 12, max = 128, message = "password must be 12-128 chars")
            String password) { }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) { }

    public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) { }
}
