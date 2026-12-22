
package com.billpayment.domain.model;

import com.billpayment.domain.enums.TransactionType;

import java.time.LocalDateTime;
import java.util.Objects;

public class Transaction {

    private final String id;
    private final TransactionType type;
    private final long amount;
    private final long balanceBefore;
    private final long balanceAfter;
    private final LocalDateTime timestamp;
    private final String referenceId;

    public Transaction(
            String id,
            TransactionType type,
            long amount,
            long balanceBefore,
            long balanceAfter,
            LocalDateTime timestamp,
            String referenceId
    ) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction ID cannot be empty"
            );
        }

        Objects.requireNonNull(type, "Transaction type cannot be null");
        Objects.requireNonNull(timestamp, "Timestamp cannot be null");

        if (amount <= 0) {
            throw new IllegalArgumentException("Transaction amount must be greater than zero");
        }

        if (balanceBefore < 0 || balanceAfter < 0) {
            throw new IllegalArgumentException("Transaction balance cannot be negative");
        }

        if (type == TransactionType.DEPOSIT) {
            if (referenceId != null) {
                throw new IllegalArgumentException("Deposit transaction cannot have a bill reference");
            }

            if (Math.addExact(balanceBefore, amount) != balanceAfter) {
                throw new IllegalArgumentException("Invalid deposit balance calculation");
            }
        }

        if (type == TransactionType.PAYMENT) {
            if (referenceId == null || referenceId.isBlank()) {
                throw new IllegalArgumentException("Payment transaction must reference a bill");
            }

            if (balanceBefore - amount != balanceAfter) {
                throw new IllegalArgumentException("Invalid payment balance calculation");
            }
        }

        this.id = id;
        this.type = type;
        this.amount = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.timestamp = timestamp;
        this.referenceId = referenceId;
    }

    public String getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public long getAmount() {
        return amount;
    }

    public long getBalanceBefore() {
        return balanceBefore;
    }

    public long getBalanceAfter() {
        return balanceAfter;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getReferenceId() {
        return referenceId;
    }
}
