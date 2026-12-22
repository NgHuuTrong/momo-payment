package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.Bill;
import com.billpayment.domain.model.PaymentSchedule;
import com.billpayment.exception.BusinessException;
import com.billpayment.exception.ResourceNotFoundException;
import com.billpayment.repository.impl.InMemoryBillRepository;
import com.billpayment.repository.impl.InMemoryPaymentScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BillServiceTest {

    private InMemoryBillRepository billRepository;
    private InMemoryPaymentScheduleRepository scheduleRepository;
    private BillService billService;

    @BeforeEach
    void setUp() {
        billRepository = new InMemoryBillRepository();
        scheduleRepository = new InMemoryPaymentScheduleRepository();

        billService = new BillService(
                billRepository,
                scheduleRepository
        );
    }

    private Bill createBill(
            String name,
            long amount,
            LocalDateTime dueDate
    ) {
        return billService.createBill(
                name,
                "Electricity Provider",
                "Monthly bill",
                amount,
                dueDate
        );
    }

    @Test
    void createBill_shouldCreatePendingBill() {
        Bill bill = createBill(
                "Electricity",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        assertNotNull(bill.getId());
        assertEquals("Electricity", bill.getName());
        assertEquals(200_000L, bill.getAmount());
        assertEquals(BillStatus.PENDING, bill.getStatus());

        assertTrue(billRepository.existsById(bill.getId()));
    }

    @Test
    void getBillById_shouldReturnBill() {
        Bill created = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        Bill found = billService.getBillById(created.getId());

        assertEquals(created.getId(), found.getId());
    }

    @Test
    void getBillById_shouldThrowWhenNotFound() {
        assertThrows(
                ResourceNotFoundException.class,
                () -> billService.getBillById("unknown")
        );
    }

    @Test
    void updateBill_shouldUpdatePendingBill() {
        Bill bill = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        billService.updateBill(
                bill.getId(),
                "Updated Internet",
                "New Provider",
                "Updated description",
                180_000L,
                LocalDateTime.of(2026, 12, 28, 12, 0)
        );

        Bill updated = billRepository.findById(bill.getId())
                .orElseThrow();

        assertEquals("Updated Internet", updated.getName());
        assertEquals("New Provider", updated.getProvider());
        assertEquals("Updated description", updated.getDescription());
        assertEquals(180_000L, updated.getAmount());
        assertEquals(
                LocalDateTime.of(2026, 12, 28, 12, 0),
                updated.getDueDate()
        );
        assertEquals(BillStatus.PENDING, updated.getStatus());
    }

    @Test
    void updateBill_shouldRejectPaidBill() {
        Bill bill = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        bill.markAsPaid();

        assertThrows(
                BusinessException.class,
                () -> billService.updateBill(
                        bill.getId(),
                        "New name",
                        "Provider",
                        "",
                        100_000L,
                        LocalDateTime.now()
                )
        );
    }

    @Test
    void updateBill_shouldRejectCancelledBill() {
        Bill bill = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        bill.cancel();

        assertThrows(
                BusinessException.class,
                () -> billService.updateBill(
                        bill.getId(),
                        "New name",
                        "Provider",
                        "",
                        100_000L,
                        LocalDateTime.now()
                )
        );
    }

    @Test
    void cancelBill_shouldCancelPendingBill() {
        Bill bill = createBill(
                "Electricity",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        billService.cancelBill(bill.getId());

        assertEquals(
                BillStatus.CANCELLED,
                billRepository.findById(bill.getId())
                        .orElseThrow()
                        .getStatus()
        );
    }

    @Test
    void cancelBill_shouldCancelActiveSchedules() {
        Bill bill = createBill(
                "Electricity",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        PaymentSchedule schedule = new PaymentSchedule(
                "schedule-1",
                bill.getId(),
                LocalDateTime.of(2026, 12, 24, 10, 0)
        );

        scheduleRepository.save(schedule);

        billService.cancelBill(bill.getId());

        PaymentSchedule savedSchedule = scheduleRepository
                .findById(schedule.getId())
                .orElseThrow();

        assertEquals(ScheduleStatus.CANCELLED, savedSchedule.getStatus());
    }

    @Test
    void deleteBill_shouldDeletePendingBill() {
        Bill bill = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        billService.deleteBill(bill.getId());

        assertFalse(billRepository.existsById(bill.getId()));
    }

    @Test
    void deleteBill_shouldDeleteActiveSchedules() {
        Bill bill = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        PaymentSchedule activeSchedule = new PaymentSchedule(
                "active-schedule",
                bill.getId(),
                LocalDateTime.of(2026, 12, 24, 10, 0)
        );

        PaymentSchedule completedSchedule = new PaymentSchedule(
                "completed-schedule",
                bill.getId(),
                LocalDateTime.of(2026, 12, 23, 10, 0)
        );

        completedSchedule.complete();

        scheduleRepository.save(activeSchedule);
        scheduleRepository.save(completedSchedule);

        billService.deleteBill(bill.getId());

        assertFalse(billRepository.existsById(bill.getId()));

        assertTrue(
                scheduleRepository.findById(activeSchedule.getId()).isEmpty()
        );

        assertTrue(
                scheduleRepository.findById(completedSchedule.getId()).isPresent()
        );
    }

    @Test
    void deleteBill_shouldRejectPaidBill() {
        Bill bill = createBill(
                "Internet",
                150_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        bill.markAsPaid();

        assertThrows(
                BusinessException.class,
                () -> billService.deleteBill(bill.getId())
        );

        assertTrue(billRepository.existsById(bill.getId()));
    }

    @Test
    void searchBills_shouldCombineCriteriaWithAnd() {
        Bill first = billService.createBill(
                "Electricity",
                "Provider A",
                "Home bill",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        billService.createBill(
                "Internet",
                "Provider A",
                "Internet bill",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        BillSearchCriteria criteria = new BillSearchCriteria(
                null,
                "electric",
                "provider a",
                null,
                200_000L,
                BillStatus.PENDING
        );

        List<Bill> results = billService.searchBills(criteria);

        assertEquals(1, results.size());
        assertEquals(first.getId(), results.get(0).getId());
    }

    @Test
    void searchBills_shouldReturnEmptyWhenNoBillMatches() {
        createBill(
                "Electricity",
                200_000L,
                LocalDateTime.of(2026, 12, 25, 10, 0)
        );

        BillSearchCriteria criteria = new BillSearchCriteria(
                null,
                "water",
                null,
                null,
                null,
                null
        );

        assertTrue(billService.searchBills(criteria).isEmpty());
    }
}
