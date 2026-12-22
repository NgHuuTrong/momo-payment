
package com.billpayment.service;

import com.billpayment.domain.enums.TransactionType;
import com.billpayment.domain.model.Transaction;
import com.billpayment.domain.model.Wallet;
import com.billpayment.exception.ResourceNotFoundException;
import com.billpayment.repository.TransactionRepository;
import com.billpayment.repository.WalletRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;

    public WalletService(
            WalletRepository walletRepository,
            TransactionRepository transactionRepository,
            Clock clock
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    public long getBalance(String walletId) {
        return findWallet(walletId).getBalance();
    }

    public void deposit(String walletId, long amount) {
        Wallet wallet = findWallet(walletId);

        long balanceBefore = wallet.getBalance();

        // Domain validates positive amount and overflow.
        wallet.deposit(amount);

        long balanceAfter = wallet.getBalance();

        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),
                TransactionType.DEPOSIT,
                amount,
                balanceBefore,
                balanceAfter,
                LocalDateTime.now(clock),
                null
        );

        walletRepository.save(wallet);
        transactionRepository.save(transaction);
    }

    private Wallet findWallet(String walletId) {
        return walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId)
                );
    }
}
