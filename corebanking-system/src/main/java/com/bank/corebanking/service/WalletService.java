package com.bank.corebanking.service;

import com.bank.corebanking.entity.Wallet;
import com.bank.corebanking.exception.NotFoundException;
import com.bank.corebanking.repository.CustomerRepository;
import com.bank.corebanking.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class WalletService {

    private final WalletRepository wallets;
    private final CustomerRepository customers;

    public WalletService(WalletRepository wallets, CustomerRepository customers) {
        this.wallets = wallets;
        this.customers = customers;
    }

    @Transactional
    public Wallet createWallet(Wallet wallet) {
        wallet.setId(null);
        if (wallet.getBalance() == null) {
            wallet.setBalance(BigDecimal.ZERO);
        }
        if (wallet.getCustomer() != null && wallet.getCustomer().getId() != null) {
            Long id = wallet.getCustomer().getId();
            wallet.setCustomer(customers.findById(id)
                    .orElseThrow(() -> new NotFoundException("Customer " + id + " not found")));
        }
        return wallets.save(wallet);
    }

    @Transactional(readOnly = true)
    public Wallet getWallet(String walletNumber) {
        return wallets.findByWalletNumber(walletNumber)
                .orElseThrow(() -> new NotFoundException("Wallet " + walletNumber + " not found"));
    }
}
