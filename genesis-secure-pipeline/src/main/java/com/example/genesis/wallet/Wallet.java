package com.example.genesis.wallet;

import jakarta.persistence.*;

@Entity
@Table(name = "wallet")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The owning user's id. Authorization is scoped against this. */
    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private String currency = "EUR";

    /** Balance in minor units (cents) to avoid floating-point money bugs. */
    @Column(nullable = false)
    private long balanceMinor = 0L;

    protected Wallet() { }

    public Wallet(Long ownerId, String currency, long balanceMinor) {
        this.ownerId = ownerId;
        this.currency = currency;
        this.balanceMinor = balanceMinor;
    }

    public Long getId() { return id; }
    public Long getOwnerId() { return ownerId; }
    public String getCurrency() { return currency; }
    public long getBalanceMinor() { return balanceMinor; }
}
