package com.billpayment.service;

import com.billpayment.domain.enums.TransactionType;
import com.billpayment.domain.model.Transaction;
import com.billpayment.domain.model.Wallet;
import com.billpayment.exception.ResourceNotFoundException;
import com.billpayment.repository.impl.InMemoryTransactionRepository;
import com.billpayment.repository.impl.InMemoryWalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WalletServiceTest {

    private static final String WALLET_ID = "wallet-1";
    private static final LocalDateTime FIXED_TIME =
            LocalDateTime.of(2026, 12, 22, 10, 0);

    private InMemoryWalletRepository walletRepository;
    private InMemoryTransactionRepository transactionRepository;
    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletRepository = new InMemoryWalletRepository();
        transactionRepository = new InMemoryTransactionRepository();

        Wallet wallet = new Wallet(WALLET_ID, 100_000L);
        walletRepository.save(wallet);

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-22T03:00:00Z"),
                ZoneId.of("Asia/Ho_Chi_Minh")
        );

        walletService = new WalletService(
                walletRepository,
                transactionRepository,
                clock
        );
    }

    @Test
    void getBalance_shouldReturnCurrentBalance() {
        assertEquals(100_000L, walletService.getBalance(WALLET_ID));
    }

    @Test
    void getBalance_shouldThrowWhenWalletNotFound() {
        assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.getBalance("unknown-wallet")
        );
    }

    @Test
    void deposit_shouldIncreaseWalletBalance() {
        walletService.deposit(WALLET_ID, 50_000L);

        assertEquals(150_000L, walletService.getBalance(WALLET_ID));
    }

    @Test
    void deposit_shouldCreateDepositTransaction() {
        walletService.deposit(WALLET_ID, 50_000L);

        List<Transaction> transactions = transactionRepository.findAll();

        assertEquals(1, transactions.size());

        Transaction transaction = transactions.get(0);

        assertEquals(TransactionType.DEPOSIT, transaction.getType());
        assertEquals(50_000L, transaction.getAmount());
        assertEquals(100_000L, transaction.getBalanceBefore());
        assertEquals(150_000L, transaction.getBalanceAfter());
        assertNull(transaction.getReferenceId());
        assertEquals(FIXED_TIME, transaction.getTimestamp());
    }

    @Test
    void deposit_shouldRejectZeroAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.deposit(WALLET_ID, 0L)
        );

        assertEquals(100_000L, walletService.getBalance(WALLET_ID));
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void deposit_shouldRejectNegativeAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.deposit(WALLET_ID, -1L)
        );

        assertEquals(100_000L, walletService.getBalance(WALLET_ID));
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void deposit_shouldRejectOverflow() {
        Wallet wallet = walletRepository.findById(WALLET_ID).orElseThrow();

        wallet.deposit(Long.MAX_VALUE - wallet.getBalance());

        assertThrows(
                ArithmeticException.class,
                () -> walletService.deposit(WALLET_ID, 1L)
        );

        assertEquals(Long.MAX_VALUE, walletService.getBalance(WALLET_ID));
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void deposit_shouldThrowWhenWalletNotFound() {
        assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.deposit("unknown-wallet", 10_000L)
        );

        assertTrue(transactionRepository.findAll().isEmpty());
    }
}
