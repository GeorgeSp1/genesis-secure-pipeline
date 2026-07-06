package com.example.genesis.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    /**
     * Derived query -> Spring Data binds the parameter; the value can never be
     * interpreted as SQL. This is the safe counterpart to the "string-concat
     * search" SQLi example from the code-review challenges (CWE-89).
     */
    List<AppUser> findByUsernameContainingIgnoreCase(String fragment);
}
