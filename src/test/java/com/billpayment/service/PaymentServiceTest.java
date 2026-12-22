package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.TransactionType;
import com.billpayment.domain.model.Bill;
import com.billpayment.domain.model.Transaction;
import com.billpayment.domain.model.Wallet;
import com.billpayment.domain.result.BatchPaymentResult;
import com.billpayment.domain.result.PaymentResult;
import com.billpayment.repository.impl.InMemoryBillRepository;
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

class PaymentServiceTest {

    private static final String WALLET_ID = "wallet-1";

    private InMemoryWalletRepository walletRepository;
    private InMemoryBillRepository billRepository;
    private InMemoryTransactionRepository transactionRepository;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        walletRepository = new InMemoryWalletRepository();
        billRepository = new InMemoryBillRepository();
        transactionRepository = new InMemoryTransactionRepository();

        walletRepository.save(new Wallet(WALLET_ID, 1_000_000L));

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-22T03:00:00Z"),
                ZoneId.of("Asia/Ho_Chi_Minh")
        );

        paymentService = new PaymentService(
                walletRepository,
                billRepository,
                transactionRepository,
                WALLET_ID,
                clock
        );
    }

    private Bill createBill(
            String id,
            long amount,
            LocalDateTime dueDate
    ) {
        Bill bill = new Bill(
                id,
                "Bill " + id,
                "Provider",
                "Test bill",
                amount,
                dueDate
        );

        billRepository.save(bill);
        return bill;
    }

    private long getBalance() {
        return walletRepository.findById(WALLET_ID)
                .orElseThrow()
                .getBalance();
    }

    @Test
    void payBill_shouldPaySuccessfully() {
        Bill bill = createBill(
                "bill-1",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        PaymentResult result = paymentService.payBill(bill.getId());

        assertTrue(result.isSuccessful());
        assertEquals(800_000L, getBalance());

        assertEquals(
                BillStatus.PAID,
                billRepository.findById(bill.getId())
                        .orElseThrow()
                        .getStatus()
        );
    }

    @Test
    void payBill_shouldCreatePaymentTransaction() {
        Bill bill = createBill(
                "bill-1",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        paymentService.payBill(bill.getId());

        List<Transaction> transactions = transactionRepository.findAll();

        assertEquals(1, transactions.size());

        Transaction transaction = transactions.get(0);

        assertEquals(TransactionType.PAYMENT, transaction.getType());
        assertEquals(200_000L, transaction.getAmount());
        assertEquals(1_000_000L, transaction.getBalanceBefore());
        assertEquals(800_000L, transaction.getBalanceAfter());
        assertEquals(bill.getId(), transaction.getReferenceId());
    }

    @Test
    void payBill_shouldFailWhenBillNotFound() {
        PaymentResult result = paymentService.payBill("unknown-bill");

        assertFalse(result.isSuccessful());
        assertEquals(1_000_000L, getBalance());
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void payBill_shouldFailWhenInsufficientBalance() {
        Bill bill = createBill(
                "bill-1",
                2_000_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        PaymentResult result = paymentService.payBill(bill.getId());

        assertFalse(result.isSuccessful());
        assertEquals(1_000_000L, getBalance());

        assertEquals(
                BillStatus.PENDING,
                bill.getStatus()
        );

        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void payBill_shouldFailWhenBillAlreadyPaid() {
        Bill bill = createBill(
                "bill-1",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        bill.markAsPaid();

        PaymentResult result = paymentService.payBill(bill.getId());

        assertFalse(result.isSuccessful());
        assertEquals(1_000_000L, getBalance());
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void payBill_shouldFailWhenBillCancelled() {
        Bill bill = createBill(
                "bill-1",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        bill.cancel();

        PaymentResult result = paymentService.payBill(bill.getId());

        assertFalse(result.isSuccessful());
        assertEquals(1_000_000L, getBalance());
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void paySelectedBills_shouldIgnoreDuplicateIds() {
        Bill bill = createBill(
                "bill-1",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        BatchPaymentResult result = paymentService.paySelectedBills(
                List.of(bill.getId(), bill.getId())
        );

        assertEquals(1, result.getSuccessCount());
        assertEquals(800_000L, getBalance());
        assertEquals(1, transactionRepository.findAll().size());
    }

    @Test
    void paySelectedBills_shouldPayBillsByDueDate() {
        Bill laterBill = createBill(
                "bill-later",
                100_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        Bill earlierBill = createBill(
                "bill-earlier",
                200_000L,
                LocalDateTime.of(2026, 12, 23, 10, 0)
        );

        paymentService.paySelectedBills(
                List.of(laterBill.getId(), earlierBill.getId())
        );

        List<Transaction> transactions = transactionRepository.findAll();

        assertEquals(2, transactions.size());

        // First transaction should belong to the earlier due bill.
        assertEquals(
                earlierBill.getId(),
                transactions.get(0).getReferenceId()
        );

        assertEquals(
                laterBill.getId(),
                transactions.get(1).getReferenceId()
        );
    }

    @Test
    void paySelectedBills_shouldContinueAfterInsufficientBalance() {
        Bill firstBill = createBill(
                "bill-1",
                800_000L,
                LocalDateTime.of(2026, 12, 23, 10, 0)
        );

        Bill secondBill = createBill(
                "bill-2",
                500_000L,
                LocalDateTime.of(2026, 12, 24, 10, 0)
        );

        Bill thirdBill = createBill(
                "bill-3",
                100_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        BatchPaymentResult result = paymentService.paySelectedBills(
                List.of(
                        firstBill.getId(),
                        secondBill.getId(),
                        thirdBill.getId()
                )
        );

        assertEquals(2, result.getSuccessCount());
        assertEquals(1, result.getFailureCount());

        assertEquals(100_000L, getBalance());

        assertEquals(BillStatus.PAID, firstBill.getStatus());
        assertEquals(BillStatus.PENDING, secondBill.getStatus());
        assertEquals(BillStatus.PAID, thirdBill.getStatus());

        assertEquals(2, transactionRepository.findAll().size());
    }

    @Test
    void paySelectedBills_shouldContinueWhenOneBillDoesNotExist() {
        Bill validBill = createBill(
                "bill-1",
                100_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        BatchPaymentResult result = paymentService.paySelectedBills(
                List.of("unknown-bill", validBill.getId())
        );

        assertEquals(1, result.getSuccessCount());
        assertEquals(1, result.getFailureCount());
        assertEquals(BillStatus.PAID, validBill.getStatus());
    }

    @Test
    void payAllPendingBills_shouldOnlyPayPendingBills() {
        Bill pendingBill = createBill(
                "pending",
                100_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        Bill paidBill = createBill(
                "paid",
                100_000L,
                LocalDateTime.of(2026, 12, 26, 10, 0)
        );

        paidBill.markAsPaid();

        BatchPaymentResult result = paymentService.payAllPendingBills();

        assertEquals(1, result.getSuccessCount());
        assertEquals(BillStatus.PAID, pendingBill.getStatus());
        assertEquals(BillStatus.PAID, paidBill.getStatus());

        assertEquals(900_000L, getBalance());
        assertEquals(1, transactionRepository.findAll().size());
    }
}