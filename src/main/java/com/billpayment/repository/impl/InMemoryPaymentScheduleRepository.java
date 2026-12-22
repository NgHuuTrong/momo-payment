
package com.billpayment.repository.impl;

import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.PaymentSchedule;
import com.billpayment.repository.PaymentScheduleRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryPaymentScheduleRepository
        implements PaymentScheduleRepository {

    private final Map<String, PaymentSchedule> schedules = new HashMap<>();

    @Override
    public Optional<PaymentSchedule> findById(String id) {
        return Optional.ofNullable(schedules.get(id));
    }

    @Override
    public List<PaymentSchedule> findAll() {
        return new ArrayList<>(schedules.values());
    }

    @Override
    public List<PaymentSchedule> findByBillId(String billId) {
        return schedules.values()
                .stream()
                .filter(schedule -> schedule.getBillId().equals(billId))
                .toList();
    }

    @Override
    public List<PaymentSchedule> findByStatus(ScheduleStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }

        return schedules.values()
                .stream()
                .filter(schedule -> schedule.getStatus() == status)
                .toList();
    }

    @Override
    public void save(PaymentSchedule schedule) {
        if (schedule == null) {
            throw new IllegalArgumentException("Payment schedule cannot be null");
        }

        schedules.put(schedule.getId(), schedule);
    }

    @Override
    public void deleteById(String id) {
        schedules.remove(id);
    }

    @Override
    public void deleteByBillIdAndStatus(
            String billId,
            ScheduleStatus status
    ) {
        schedules.values().removeIf(schedule ->
                schedule.getBillId().equals(billId) && schedule.getStatus() == status
        );
    }
}
