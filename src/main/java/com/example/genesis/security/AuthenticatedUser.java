package com.example.genesis.security;

/**
 * Immutable principal placed in the SecurityContext after a JWT is verified.
 * Carries the numeric user id so authorization can be scoped at the data layer
 * (the fix for IDOR/BOLA) rather than trusting an id from the request.
 */
public record AuthenticatedUser(Long id, String username) {
}
