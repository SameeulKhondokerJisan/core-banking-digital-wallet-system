package com.bank.corebanking.controller;

import com.bank.corebanking.dto.DepositWithdrawRequest;
import com.bank.corebanking.entity.Account;
import com.bank.corebanking.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Account createAccount(@Valid @RequestBody Account account) {
        return service.createAccount(account);
    }

    @GetMapping("/{accountNumber}")
    public Account getAccount(@PathVariable String accountNumber) {
        return service.getAccount(accountNumber);
    }

    /** Adds money to an account and returns the account with its new balance. */
    @PostMapping("/deposit")
    public Account deposit(@Valid @RequestBody DepositWithdrawRequest req) {
        return service.deposit(req.getAccountNumber(), req.getAmount());
    }

    /** Takes money out of an account and returns the account with its new balance. */
    @PostMapping("/withdraw")
    public Account withdraw(@Valid @RequestBody DepositWithdrawRequest req) {
        return service.withdraw(req.getAccountNumber(), req.getAmount());
    }
}
