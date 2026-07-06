package com.example.genesis.wallet;

import com.example.genesis.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    /** Your own wallet, resolved from the verified token - no id in the path. */
    @GetMapping("/me")
    public WalletDto myWallet(@AuthenticationPrincipal AuthenticatedUser user) {
        return walletService.getMyWallet(user.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * Look up by id, BUT scoped to the caller. A foreign id returns 404
     * (not 403, to avoid confirming the wallet exists). This is the secure
     * counterpart to the classic IDOR wallet endpoint.
     */
    @GetMapping("/{walletId}")
    public WalletDto walletById(@AuthenticationPrincipal AuthenticatedUser user,
                                @PathVariable Long walletId) {
        return walletService.getForOwner(user.id(), walletId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
