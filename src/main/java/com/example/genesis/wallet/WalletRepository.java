package com.example.genesis.wallet;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByOwnerId(Long ownerId);

    /**
     * The IDOR/BOLA fix: the query is scoped to the owner, so requesting a
     * wallet id you don't own simply returns empty -> 404, never another
     * player's data (CWE-639, OWASP API #1).
     */
    Optional<Wallet> findByIdAndOwnerId(Long id, Long ownerId);
}
