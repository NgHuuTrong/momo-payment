
package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.Bill;
import com.billpayment.domain.model.PaymentSchedule;
import com.billpayment.domain.result.BatchPaymentResult;
import com.billpayment.domain.result.PaymentResult;
import com.billpayment.exception.BusinessException;
import com.billpayment.exception.ResourceNotFoundException;
import com.billpayment.repository.BillRepository;
import com.billpayment.repository.PaymentScheduleRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class PaymentScheduleService {

    private final BillRepository billRepository;
    private final PaymentScheduleRepository scheduleRepository;
    private final PaymentService paymentService;
    private final Clock clock;

    public PaymentScheduleService(
            BillRepository billRepository,
            PaymentScheduleRepository scheduleRepository,
            PaymentService paymentService,
            Clock clock
    ) {
        this.billRepository = billRepository;
        this.scheduleRepository = scheduleRepository;
        this.paymentService = paymentService;
        this.clock = clock;
    }

    public PaymentSchedule createSchedule(
            String billId,
            LocalDateTime scheduledAt
    ) {
        Bill bill = findBill(billId);

        if (bill.getStatus() != BillStatus.PENDING) {
            throw new BusinessException("Only pending bills can have a payment schedule");
        }

        if (scheduledAt == null || !scheduledAt.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessException("Scheduled time must be in the future");
        }

        boolean hasActiveSchedule = scheduleRepository
                .findByBillId(billId)
                .stream()
                .anyMatch(schedule -> schedule.getStatus() == ScheduleStatus.ACTIVE);

        if (hasActiveSchedule) {
            throw new BusinessException("Bill already has an active payment schedule");
        }

        PaymentSchedule schedule = new PaymentSchedule(
                UUID.randomUUID().toString(),
                billId,
                scheduledAt
        );

        scheduleRepository.save(schedule);
        return schedule;
    }

    public void cancelSchedule(String scheduleId) {
        PaymentSchedule schedule = findSchedule(scheduleId);

        if (schedule.getStatus() != ScheduleStatus.ACTIVE) {
            throw new BusinessException("Only active schedules can be cancelled");
        }

        schedule.cancel();
        scheduleRepository.save(schedule);
    }

    public List<PaymentSchedule> getAllSchedules() {
        return scheduleRepository.findAll();
    }

    public List<PaymentSchedule> getSchedulesByBillId(String billId) {
        return scheduleRepository.findByBillId(billId);
    }

    public BatchPaymentResult executeDueSchedules() {
        LocalDateTime now = LocalDateTime.now(clock);

        List<PaymentSchedule> dueSchedules = scheduleRepository
                .findByStatus(ScheduleStatus.ACTIVE)
                .stream()
                .filter(schedule ->
                        !schedule.getScheduledAt().isAfter(now)
                )
                .sorted(
                        Comparator.comparing(
                                PaymentSchedule::getScheduledAt
                        ).thenComparing(PaymentSchedule::getId)
                )
                .toList();

        List<PaymentResult> results = new ArrayList<>();

        for (PaymentSchedule schedule : dueSchedules) {
            Bill bill = billRepository
                    .findById(schedule.getBillId())
                    .orElse(null);

            if (bill == null) {
                schedule.fail();
                scheduleRepository.save(schedule);

                results.add(PaymentResult.failure(
                        schedule.getBillId(),
                        "Bill not found for scheduled payment"
                ));
                continue;
            }

            if (bill.getStatus() == BillStatus.PAID) {
                schedule.complete();
                scheduleRepository.save(schedule);

                results.add(PaymentResult.failure(
                        bill.getId(),
                        "Bill was already paid"
                ));
                continue;
            }

            if (bill.getStatus() != BillStatus.PENDING) {
                schedule.cancel();
                scheduleRepository.save(schedule);

                results.add(PaymentResult.failure(
                        bill.getId(),
                        "Bill is no longer pending"
                ));
                continue;
            }

            PaymentResult result = paymentService.payBill(bill.getId());

            if (result.isSuccessful()) {
                schedule.complete();
            } else {
                // Không tự động retry nếu thanh toán thất bại, để tránh việc trừ tiền nhiều lần.
                schedule.fail();
            }

            scheduleRepository.save(schedule);
            results.add(result);
        }

        return new BatchPaymentResult(results);
    }

    private Bill findBill(String billId) {
        return billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + billId));
    }

    private PaymentSchedule findSchedule(String scheduleId) {
        return scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + scheduleId));
    }
}
