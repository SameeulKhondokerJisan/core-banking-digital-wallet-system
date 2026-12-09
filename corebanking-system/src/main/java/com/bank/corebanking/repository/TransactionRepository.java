package com.bank.corebanking.repository;

import com.bank.corebanking.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    /** Every ledger entry that moved money into or out of one account, newest first. */
    List<Transaction> findBySourceOrDestinationOrderByIdDesc(String source, String destination);
}
