package com.billpayment.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WalletTest {

    @Test
    void shouldCreateWalletWithInitialBalance() {
        Wallet wallet = new Wallet("W001", 100_000);

        assertEquals("W001", wallet.getId());
        assertEquals(100_000, wallet.getBalance());
    }

    @Test
    void shouldCreateWalletWithZeroBalance() {
        Wallet wallet = new Wallet("W001", 0);

        assertEquals(0, wallet.getBalance());
    }

    @Test
    void shouldRejectNegativeInitialBalance() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Wallet("W001", -100)
        );
    }

    @Test
    void shouldRejectEmptyWalletId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Wallet("", 100)
        );
    }

    @Test
    void shouldDepositSuccessfully() {
        Wallet wallet = new Wallet("W001", 100_000);

        wallet.deposit(50_000);

        assertEquals(150_000, wallet.getBalance());
    }

    @Test
    void shouldRejectZeroDeposit() {
        Wallet wallet = new Wallet("W001", 100_000);

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.deposit(0)
        );

        assertEquals(100_000, wallet.getBalance());
    }

    @Test
    void shouldRejectNegativeDeposit() {
        Wallet wallet = new Wallet("W001", 100_000);

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.deposit(-100)
        );

        assertEquals(100_000, wallet.getBalance());
    }

    @Test
    void shouldRejectDepositWhenOverflowOccurs() {
        Wallet wallet = new Wallet("W001", Long.MAX_VALUE);

        assertThrows(
                ArithmeticException.class,
                () -> wallet.deposit(1)
        );

        assertEquals(Long.MAX_VALUE, wallet.getBalance());
    }

    @Test
    void shouldDeductSuccessfully() {
        Wallet wallet = new Wallet("W001", 100_000);

        wallet.deduct(40_000);

        assertEquals(60_000, wallet.getBalance());
    }

    @Test
    void shouldAllowDeductingEntireBalance() {
        Wallet wallet = new Wallet("W001", 100_000);

        wallet.deduct(100_000);

        assertEquals(0, wallet.getBalance());
    }

    @Test
    void shouldRejectDeductionWhenInsufficientBalance() {
        Wallet wallet = new Wallet("W001", 100_000);

        assertThrows(
                IllegalStateException.class,
                () -> wallet.deduct(150_000)
        );

        assertEquals(100_000, wallet.getBalance());
    }

    @Test
    void shouldRejectZeroDeduction() {
        Wallet wallet = new Wallet("W001", 100_000);

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.deduct(0)
        );

        assertEquals(100_000, wallet.getBalance());
    }

    @Test
    void shouldRejectNegativeDeduction() {
        Wallet wallet = new Wallet("W001", 100_000);

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.deduct(-100)
        );

        assertEquals(100_000, wallet.getBalance());
    }
}
