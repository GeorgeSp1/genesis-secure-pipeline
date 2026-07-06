package com.example.genesis.auth;

import com.example.genesis.auth.AuthDtos.LoginRequest;
import com.example.genesis.auth.AuthDtos.RegisterRequest;
import com.example.genesis.auth.AuthDtos.TokenResponse;
import com.example.genesis.security.JwtService;
import com.example.genesis.user.AppUser;
import com.example.genesis.user.AppUserRepository;
import com.example.genesis.wallet.Wallet;
import com.example.genesis.wallet.WalletRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AppUserRepository users;
    private final WalletRepository wallets;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(AppUserRepository users, WalletRepository wallets,
                          PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.wallets = wallets;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest req) {
        if (users.existsByUsername(req.username())) {
            // Generic conflict; do not reveal more than necessary.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username unavailable");
        }
        AppUser user = users.save(new AppUser(req.username(), encoder.encode(req.password())));
        wallets.save(new Wallet(user.getId(), "EUR", 0L));
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        // One generic error for "no such user" and "wrong password" so the
        // endpoint can't be used to enumerate accounts.
        AppUser user = users.findByUsername(req.username())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        String token = jwt.issue(user.getId(), user.getUsername());
        return new TokenResponse(token, "Bearer", 900);
    }
}
