package com.bank.corebanking.controller;

import com.bank.corebanking.dto.TransferRequest;
import com.bank.corebanking.entity.Transaction;
import com.bank.corebanking.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping("/transfer")
    public Transaction transfer(@Valid @RequestBody TransferRequest request) {
        return service.transfer(request.getFromAccount(), request.getToAccount(), request.getAmount());
    }

    /** Ledger of one account: deposits, withdrawals and transfers in or out, newest first. */
    @GetMapping
    public List<Transaction> history(@RequestParam("account") String accountNumber) {
        return service.history(accountNumber);
    }
}
