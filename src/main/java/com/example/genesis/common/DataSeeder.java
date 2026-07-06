package com.example.genesis.common;

import com.example.genesis.user.AppUser;
import com.example.genesis.user.AppUserRepository;
import com.example.genesis.wallet.Wallet;
import com.example.genesis.wallet.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds two demo players so the API is explorable immediately.
 * DEV/DEMO ONLY - excluded from the "prod" profile. Credentials are printed
 * to the log purely for local exploration.
 */
@Component
@Profile("!prod")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppUserRepository users;
    private final WalletRepository wallets;
    private final PasswordEncoder encoder;

    public DataSeeder(AppUserRepository users, WalletRepository wallets, PasswordEncoder encoder) {
        this.users = users;
        this.wallets = wallets;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        seed("alice", "correct-horse-battery", 12_500L);   // EUR 125.00
        seed("bob",   "correct-horse-battery", 3_000L);    // EUR 30.00
        log.warn("Seeded demo users alice/bob (password: 'correct-horse-battery'). DEMO ONLY.");
    }

    private void seed(String username, String password, long balanceMinor) {
        AppUser user = users.save(new AppUser(username, encoder.encode(password)));
        wallets.save(new Wallet(user.getId(), "EUR", balanceMinor));
    }
}
