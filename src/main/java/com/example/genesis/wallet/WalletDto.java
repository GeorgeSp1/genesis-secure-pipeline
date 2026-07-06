package com.example.genesis.wallet;

/** Response projection - deliberately excludes ownerId and internal fields. */
public record WalletDto(Long walletId, String currency, long balanceMinor) {
    public static WalletDto from(Wallet w) {
        return new WalletDto(w.getId(), w.getCurrency(), w.getBalanceMinor());
    }
}
