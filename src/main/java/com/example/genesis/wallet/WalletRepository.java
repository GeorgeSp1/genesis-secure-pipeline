package com.example.genesis.wallet;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByOwnerId(Long ownerId);

    /**
     * The IDOR/BOLA fix: the query is scoped to the owner, so requesting a
     * wallet id you don't own simply returns empty -> 404, never another
     * player's data (CWE-639, OWASP API #1).
     *
     * Explicit @Query avoids any ambiguity in Spring Data's property-name parsing
     * with camelCase field names.
     */
    @Query("SELECT w FROM Wallet w WHERE w.id = :id AND w.ownerId = :ownerId")
    Optional<Wallet> findByIdAndOwnerId(@Param("id") Long id, @Param("ownerId") Long ownerId);
}
