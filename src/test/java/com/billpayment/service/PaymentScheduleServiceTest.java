
package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.Bill;
import com.billpayment.domain.model.PaymentSchedule;
import com.billpayment.domain.model.Transaction;
import com.billpayment.domain.model.Wallet;
import com.billpayment.domain.result.BatchPaymentResult;
import com.billpayment.repository.impl.InMemoryBillRepository;
import com.billpayment.repository.impl.InMemoryPaymentScheduleRepository;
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

class PaymentScheduleServiceTest {

    private static final String WALLET_ID = "wallet-1";

    private static final LocalDateTime NOW =
            LocalDateTime.of(2026, 12, 22, 10, 0);

    private InMemoryBillRepository billRepository;
    private InMemoryPaymentScheduleRepository scheduleRepository;
    private InMemoryWalletRepository walletRepository;
    private InMemoryTransactionRepository transactionRepository;

    private PaymentService paymentService;
    private PaymentScheduleService scheduleService;

    @BeforeEach
    void setUp() {
        billRepository = new InMemoryBillRepository();
        scheduleRepository = new InMemoryPaymentScheduleRepository();
        walletRepository = new InMemoryWalletRepository();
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

        scheduleService = new PaymentScheduleService(
                billRepository,
                scheduleRepository,
                paymentService,
                clock
        );
    }

    private Bill createBill(String id, long amount) {
        Bill bill = new Bill(
                id,
                "Bill " + id,
                "Provider",
                "Test bill",
                amount,
                NOW.plusDays(3)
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
    void createSchedule_shouldCreateActiveSchedule() {
        Bill bill = createBill("bill-1", 100_000L);

        PaymentSchedule schedule = scheduleService.createSchedule(
                bill.getId(),
                NOW.plusHours(2)
        );

        assertNotNull(schedule.getId());
        assertEquals(bill.getId(), schedule.getBillId());
        assertEquals(ScheduleStatus.ACTIVE, schedule.getStatus());

        assertTrue(
                scheduleRepository.findById(schedule.getId()).isPresent()
        );
    }

    @Test
    void createSchedule_shouldRejectPastTime() {
        Bill bill = createBill("bill-1", 100_000L);

        assertThrows(
                com.billpayment.exception.BusinessException.class,
                () -> scheduleService.createSchedule(
                        bill.getId(),
                        NOW.minusMinutes(1)
                )
        );
    }

    @Test
    void createSchedule_shouldRejectCurrentTime() {
        Bill bill = createBill("bill-1", 100_000L);

        assertThrows(
                com.billpayment.exception.BusinessException.class,
                () -> scheduleService.createSchedule(
                        bill.getId(),
                        NOW
                )
        );
    }

    @Test
    void createSchedule_shouldRejectPaidBill() {
        Bill bill = createBill("bill-1", 100_000L);
        bill.markAsPaid();

        assertThrows(
                com.billpayment.exception.BusinessException.class,
                () -> scheduleService.createSchedule(
                        bill.getId(),
                        NOW.plusHours(2)
                )
        );
    }

    @Test
    void createSchedule_shouldRejectSecondActiveSchedule() {
        Bill bill = createBill("bill-1", 100_000L);

        scheduleService.createSchedule(
                bill.getId(),
                NOW.plusHours(2)
        );

        assertThrows(
                com.billpayment.exception.BusinessException.class,
                () -> scheduleService.createSchedule(
                        bill.getId(),
                        NOW.plusHours(3)
                )
        );
    }

    @Test
    void cancelSchedule_shouldCancelActiveSchedule() {
        Bill bill = createBill("bill-1", 100_000L);

        PaymentSchedule schedule = scheduleService.createSchedule(
                bill.getId(),
                NOW.plusHours(2)
        );

        scheduleService.cancelSchedule(schedule.getId());

        assertEquals(
                ScheduleStatus.CANCELLED,
                scheduleRepository.findById(schedule.getId())
                        .orElseThrow()
                        .getStatus()
        );

        assertEquals(BillStatus.PENDING, bill.getStatus());
    }

    @Test
    void executeDueSchedules_shouldPayDueBill() {
        Bill bill = createBill("bill-1", 100_000L);

        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                bill.getId(),
                NOW
        );

        scheduleRepository.save(schedule);

        BatchPaymentResult result = scheduleService.executeDueSchedules();

        assertEquals(1, result.getSuccessCount());

        assertEquals(BillStatus.PAID, bill.getStatus());

        assertEquals(
                ScheduleStatus.COMPLETED,
                schedule.getStatus()
        );

        assertEquals(900_000L, getBalance());
        assertEquals(1, transactionRepository.findAll().size());
    }

    @Test
    void executeDueSchedules_shouldNotExecuteFutureSchedule() {
        Bill bill = createBill("bill-1", 100_000L);

        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                bill.getId(),
                NOW.plusHours(1)
        );

        scheduleRepository.save(schedule);

        BatchPaymentResult result = scheduleService.executeDueSchedules();

        assertEquals(0, result.getSuccessCount());
        assertEquals(0, result.getFailureCount());

        assertEquals(ScheduleStatus.ACTIVE, schedule.getStatus());
        assertEquals(BillStatus.PENDING, bill.getStatus());

        assertEquals(1_000_000L, getBalance());
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void executeDueSchedules_shouldFailWhenInsufficientBalance() {
        Bill bill = createBill("bill-1", 2_000_000L);

        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                bill.getId(),
                NOW
        );

        scheduleRepository.save(schedule);

        BatchPaymentResult result = scheduleService.executeDueSchedules();

        assertEquals(0, result.getSuccessCount());
        assertEquals(1, result.getFailureCount());

        assertEquals(BillStatus.PENDING, bill.getStatus());
        assertEquals(ScheduleStatus.FAILED, schedule.getStatus());

        assertEquals(1_000_000L, getBalance());
        assertTrue(transactionRepository.findAll().isEmpty());
    }

    @Test
    void executeDueSchedules_shouldNotPayBillTwiceWhenAlreadyPaid() {
        Bill bill = createBill("bill-1", 100_000L);

        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                bill.getId(),
                NOW
        );

        scheduleRepository.save(schedule);

        // Simulate manual payment before schedule execution.
        paymentService.payBill(bill.getId());

        long balanceAfterManualPayment = getBalance();
        int transactionCountAfterManualPayment =
                transactionRepository.findAll().size();

        scheduleService.executeDueSchedules();

        assertEquals(BillStatus.PAID, bill.getStatus());
        assertEquals(ScheduleStatus.COMPLETED, schedule.getStatus());

        assertEquals(balanceAfterManualPayment, getBalance());

        assertEquals(
                transactionCountAfterManualPayment,
                transactionRepository.findAll().size()
        );
    }

    @Test
    void executeDueSchedules_shouldNotExecuteSameScheduleTwice() {
        Bill bill = createBill("bill-1", 100_000L);

        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                bill.getId(),
                NOW
        );

        scheduleRepository.save(schedule);

        scheduleService.executeDueSchedules();

        long balanceAfterFirstExecution = getBalance();
        List<Transaction> transactionsAfterFirstExecution =
                transactionRepository.findAll();

        scheduleService.executeDueSchedules();

        assertEquals(
                balanceAfterFirstExecution,
                getBalance()
        );

        assertEquals(
                transactionsAfterFirstExecution.size(),
                transactionRepository.findAll().size()
        );

        assertEquals(ScheduleStatus.COMPLETED, schedule.getStatus());
    }

    @Test
    void executeDueSchedules_shouldFailWhenBillDoesNotExist() {
        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                "deleted-bill",
                NOW
        );

        scheduleRepository.save(schedule);

        BatchPaymentResult result = scheduleService.executeDueSchedules();

        assertEquals(1, result.getFailureCount());
        assertEquals(ScheduleStatus.FAILED, schedule.getStatus());

        assertEquals(1_000_000L, getBalance());
        assertTrue(transactionRepository.findAll().isEmpty());
    }
}
