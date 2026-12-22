
package com.billpayment.domain.model;

public class Wallet {

    private final String id;
    private long balance;

    public Wallet(String id, long initialBalance) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Wallet ID cannot be empty");
        }

        if (initialBalance < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative");
        }

        this.id = id;
        this.balance = initialBalance;
    }

    public void deposit(long amount) {
        validatePositiveAmount(amount);

        this.balance = Math.addExact(this.balance, amount);
    }

    public void deduct(long amount) {
        validatePositiveAmount(amount);

        if (amount > balance) {
            throw new IllegalStateException("Insufficient wallet balance");
        }

        this.balance -= amount;
    }

    private void validatePositiveAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }

    public String getId() {
        return id;
    }

    public long getBalance() {
        return balance;
    }
}
