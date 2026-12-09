package com.bank.corebanking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One ledger entry: a deposit, a withdrawal or a transfer between two accounts. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    public static final String DEPOSIT = "DEPOSIT";
    public static final String WITHDRAWAL = "WITHDRAWAL";
    public static final String TRANSFER = "TRANSFER";
    /** The balance an account was opened with. */
    public static final String OPENING_BALANCE = "OPENING_BALANCE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;

    /** Account the money left; empty for deposits. */
    private String source;

    /** Account the money went to; empty for withdrawals. */
    private String destination;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    private LocalDateTime timestamp;

    public static Transaction of(String type, String source, String destination, BigDecimal amount) {
        return new Transaction(null, type, source, destination, amount, LocalDateTime.now());
    }
}
