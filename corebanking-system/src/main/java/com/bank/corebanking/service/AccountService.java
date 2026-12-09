package com.bank.corebanking.service;

import com.bank.corebanking.entity.Account;
import com.bank.corebanking.entity.Transaction;
import com.bank.corebanking.exception.InsufficientFundsException;
import com.bank.corebanking.exception.NotFoundException;
import com.bank.corebanking.repository.AccountRepository;
import com.bank.corebanking.repository.CustomerRepository;
import com.bank.corebanking.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AccountService {

    private final AccountRepository accounts;
    private final CustomerRepository customers;
    private final TransactionRepository transactions;

    public AccountService(AccountRepository accounts, CustomerRepository customers,
                          TransactionRepository transactions) {
        this.accounts = accounts;
        this.customers = customers;
        this.transactions = transactions;
    }

    @Transactional
    public Account createAccount(Account account) {
        // An id in the request body would make save() overwrite that existing account.
        account.setId(null);
        if (account.getBalance() == null) {
            account.setBalance(BigDecimal.ZERO);
        }
        if (account.getCustomer() != null && account.getCustomer().getId() != null) {
            Long id = account.getCustomer().getId();
            account.setCustomer(customers.findById(id)
                    .orElseThrow(() -> new NotFoundException("Customer " + id + " not found")));
        }
        Account saved = accounts.save(account);
        if (saved.getBalance().signum() > 0) {
            transactions.save(Transaction.of(Transaction.OPENING_BALANCE, null,
                    saved.getAccountNumber(), saved.getBalance()));
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Account getAccount(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new NotFoundException("Account " + accountNumber + " not found"));
    }

    @Transactional
    public Account deposit(String accountNumber, BigDecimal amount) {
        Account account = getAccount(accountNumber);
        account.setBalance(account.getBalance().add(amount));
        transactions.save(Transaction.of(Transaction.DEPOSIT, null, accountNumber, amount));
        return accounts.save(account);
    }

    @Transactional
    public Account withdraw(String accountNumber, BigDecimal amount) {
        Account account = getAccount(accountNumber);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(accountNumber);
        }
        account.setBalance(account.getBalance().subtract(amount));
        transactions.save(Transaction.of(Transaction.WITHDRAWAL, accountNumber, null, amount));
        return accounts.save(account);
    }
}
