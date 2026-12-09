package com.bank.corebanking.service;

import com.bank.corebanking.entity.Account;
import com.bank.corebanking.entity.Transaction;
import com.bank.corebanking.exception.InsufficientFundsException;
import com.bank.corebanking.exception.InvalidTransferException;
import com.bank.corebanking.exception.NotFoundException;
import com.bank.corebanking.repository.AccountRepository;
import com.bank.corebanking.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransactionService {

    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public TransactionService(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    @Transactional
    public Transaction transfer(String from, String to, BigDecimal amount) {
        if (from.equals(to)) {
            throw new InvalidTransferException("Source and destination accounts must be different");
        }
        Account sender = find(from);
        Account receiver = find(to);
        if (sender.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(from);
        }
        sender.setBalance(sender.getBalance().subtract(amount));
        receiver.setBalance(receiver.getBalance().add(amount));
        accounts.save(sender);
        accounts.save(receiver);
        return transactions.save(Transaction.of(Transaction.TRANSFER, from, to, amount));
    }

    @Transactional(readOnly = true)
    public List<Transaction> history(String accountNumber) {
        find(accountNumber);
        return transactions.findBySourceOrDestinationOrderByIdDesc(accountNumber, accountNumber);
    }

    private Account find(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new NotFoundException("Account " + accountNumber + " not found"));
    }
}
