# Architecture & security decisions

## Stack
Spring Boot 3.3 (Java 21) · Spring Security 6 · Spring Data JPA · H2 (in-memory) · jjwt 0.12 · Maven.

## Request flow
```
Client ──Bearer JWT──▶ JwtAuthenticationFilter ──verify(sig, iss, aud, exp)──▶ SecurityContext
                                                                                    │
                                        authorizeHttpRequests (stateless)           ▼
                                                                            Controller
                                                                                    │
                                          WalletService.getForOwner(ownerId, id)    ▼
                                          (authorization scoped at the data layer)  Repository
```

## Key decisions and why
- **Stateless JWT, session policy STATELESS.** No server session; CSRF protection is disabled deliberately because CSRF targets cookie/session auth — documented in `SecurityConfig`, not an oversight.
- **Authorization at the data layer.** `findByIdAndOwnerId` means an attacker-supplied wallet id that isn't yours returns empty → 404. Route-level role checks are treated as an additional layer, never the primary control. Returning 404 (not 403) avoids confirming the resource exists.
- **Algorithm pinning on JWT verify.** `verifyWith(SecretKey)` fixes the HMAC family, so `alg: none` and RS256→HS256 confusion are rejected structurally. `iss`/`aud`/`exp` are all validated.
- **Money as minor units (`long`).** Avoids floating-point rounding bugs on balances.
- **Secrets from the environment.** `JWT_SECRET` is read from config; a blank value yields an ephemeral dev key with a loud warning, so the app runs out of the box without a committed secret.
- **Non-leaky errors.** `server.error.include-stacktrace: never` plus a global handler returning generic messages.
- **Distroless, non-root runtime.** No shell, minimal packages → smaller attack surface, and cleaner Trivy image results.

## What is intentionally out of scope
Rate limiting, refresh tokens/rotation, MFA, a real database and migrations, and full RBAC are all noted as next steps rather than implemented — the goal is a focused, readable demonstration of the core secure patterns and the pipeline around them.
