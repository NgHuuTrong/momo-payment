
package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.TransactionType;
import com.billpayment.domain.model.Bill;
import com.billpayment.domain.model.Transaction;
import com.billpayment.domain.model.Wallet;
import com.billpayment.domain.result.BatchPaymentResult;
import com.billpayment.domain.result.PaymentResult;
import com.billpayment.repository.BillRepository;
import com.billpayment.repository.TransactionRepository;
import com.billpayment.repository.WalletRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PaymentService {

    private final WalletRepository walletRepository;
    private final BillRepository billRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;
    private final String walletId;

    public PaymentService(
            WalletRepository walletRepository,
            BillRepository billRepository,
            TransactionRepository transactionRepository,
            String walletId,
            Clock clock
    ) {
        this.walletRepository = walletRepository;
        this.billRepository = billRepository;
        this.transactionRepository = transactionRepository;
        this.walletId = walletId;
        this.clock = clock;
    }

    public PaymentResult payBill(String billId) {
        Bill bill = billRepository.findById(billId).orElse(null);

        if (bill == null) {
            return PaymentResult.failure(
                    billId,
                    "Bill not found"
            );
        }

        if (bill.getStatus() != BillStatus.PENDING) {
            return PaymentResult.failure(
                    billId,
                    "Only pending bills can be paid"
            );
        }

        Wallet wallet = walletRepository.findById(walletId).orElse(null);

        if (wallet == null) {
            return PaymentResult.failure(
                    billId,
                    "Wallet not found"
            );
        }

        long amount = bill.getAmount();
        long balanceBefore = wallet.getBalance();

        if (balanceBefore < amount) {
            return PaymentResult.failure(
                    billId,
                    "Insufficient wallet balance"
            );
        }

        long balanceAfter = balanceBefore - amount;

        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),
                TransactionType.PAYMENT,
                amount,
                balanceBefore,
                balanceAfter,
                LocalDateTime.now(clock),
                bill.getId()
        );

        wallet.deduct(amount);
        bill.markAsPaid();

        walletRepository.save(wallet);
        billRepository.save(bill);
        transactionRepository.save(transaction);

        return PaymentResult.success(
                bill.getId(),
                transaction.getId()
        );
    }

    public BatchPaymentResult paySelectedBills(List<String> billIds) {
        if (billIds == null) {
            throw new IllegalArgumentException(
                    "Bill IDs cannot be null"
            );
        }

        Set<String> seenIds = new HashSet<>();
        List<PaymentResult> results = new ArrayList<>();
        List<Bill> billsToPay = new ArrayList<>();

        for (String billId : billIds) {
            if (billId == null || billId.isBlank()) {
                results.add(PaymentResult.failure(
                        billId,
                        "Bill ID cannot be null or blank"
                ));
                continue;
            }

            if (!seenIds.add(billId)) {
                continue;
            }

            Bill bill = billRepository.findById(billId).orElse(null);

            if (bill == null) {
                results.add(PaymentResult.failure(
                        billId,
                        "Bill not found"
                ));
                continue;
            }

            if (bill.getStatus() != BillStatus.PENDING) {
                results.add(PaymentResult.failure(
                        billId,
                        "Only pending bills can be paid"
                ));
                continue;
            }

            billsToPay.add(bill);
        }

        // Sort theo ngày để ưu tiên các payment tới due date trước
        billsToPay.sort((first, second) -> {
            int dateComparison =
                    first.getDueDate().compareTo(second.getDueDate());

            if (dateComparison != 0) {
                return dateComparison;
            }

            return first.getId().compareTo(second.getId());
        });

        for (Bill bill : billsToPay) {
            results.add(payBill(bill.getId()));
        }

        return new BatchPaymentResult(results);
    }

    public BatchPaymentResult payAllPendingBills() {
        List<String> pendingBillIds = billRepository
                .findByStatus(BillStatus.PENDING)
                .stream()
                .map(Bill::getId)
                .toList();

        return paySelectedBills(pendingBillIds);
    }
}
