package com.example.genesis.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Issues and verifies JSON Web Tokens.
 *
 * Security properties demonstrated:
 *  - The signature is ALWAYS verified (fixes CWE-347). We never trust an
 *    unverified payload.
 *  - The algorithm is pinned to HMAC-SHA via verifyWith(SecretKey), so
 *    "alg: none" and RS256->HS256 confusion are rejected by construction.
 *  - issuer + audience are validated.
 *  - The signing secret comes from the environment, never from source.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final String configuredSecret;
    private final String issuer;
    private final String audience;
    private final Duration ttl;

    private SecretKey key;

    public JwtService(
            @Value("${app.jwt.secret:}") String configuredSecret,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.audience}") String audience,
            @Value("${app.jwt.ttl}") Duration ttl) {
        this.configuredSecret = configuredSecret;
        this.issuer = issuer;
        this.audience = audience;
        this.ttl = ttl;
    }

    @PostConstruct
    void init() {
        if (configuredSecret == null || configuredSecret.isBlank()) {
            // Dev convenience only: ephemeral key so the app runs out of the box.
            this.key = Jwts.SIG.HS256.key().build();
            log.warn("app.jwt.secret is blank -> generated an EPHEMERAL dev signing key. "
                    + "Tokens will not survive a restart. Set JWT_SECRET in real environments.");
        } else {
            byte[] bytes = configuredSecret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException(
                        "app.jwt.secret must be at least 32 bytes for HS256");
            }
            this.key = Keys.hmacShaKeyFor(bytes);
        }
    }

    public String issue(Long userId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .audience().add(audience).and()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)                 // pins HMAC; alg is not attacker-controlled
                .compact();
    }

    /**
     * Verifies signature, issuer and expiry, then checks the audience.
     * Throws JwtException on any failure (caller treats it as unauthenticated).
     */
    public AuthenticatedUser verify(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (claims.getAudience() == null || !claims.getAudience().contains(audience)) {
            throw new io.jsonwebtoken.JwtException("Invalid audience");
        }
        Long userId = Long.valueOf(claims.getSubject());
        String username = claims.get("username", String.class);
        return new AuthenticatedUser(userId, username);
    }
}
