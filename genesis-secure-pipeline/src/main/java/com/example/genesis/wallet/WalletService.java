package com.example.genesis.wallet;

import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class WalletService {

    private final WalletRepository wallets;

    public WalletService(WalletRepository wallets) {
        this.wallets = wallets;
    }

    public Optional<WalletDto> getMyWallet(Long ownerId) {
        return wallets.findByOwnerId(ownerId).map(WalletDto::from);
    }

    /** Authorization enforced at the data layer, not by trusting the path id. */
    public Optional<WalletDto> getForOwner(Long ownerId, Long walletId) {
        return wallets.findByIdAndOwnerId(walletId, ownerId).map(WalletDto::from);
    }
}
