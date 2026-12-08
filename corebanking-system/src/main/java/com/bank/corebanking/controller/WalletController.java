package com.bank.corebanking.controller;

import com.bank.corebanking.entity.Wallet;
import com.bank.corebanking.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wallets")
public class WalletController {

    private final WalletService service;

    public WalletController(WalletService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Wallet createWallet(@Valid @RequestBody Wallet wallet) {
        return service.createWallet(wallet);
    }

    @GetMapping("/{walletNumber}")
    public Wallet getWallet(@PathVariable String walletNumber) {
        return service.getWallet(walletNumber);
    }
}
