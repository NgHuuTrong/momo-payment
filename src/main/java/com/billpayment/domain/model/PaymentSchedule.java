
package com.billpayment.domain.model;

import com.billpayment.domain.enums.ScheduleStatus;

import java.time.LocalDateTime;
import java.util.Objects;

public class PaymentSchedule {

    private final String id;
    private final String billId;
    private final LocalDateTime scheduledAt;

    private ScheduleStatus status;

    public PaymentSchedule(
            String id,
            String billId,
            LocalDateTime scheduledAt
    ) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Schedule ID cannot be empty");
        }

        if (billId == null || billId.isBlank()) {
            throw new IllegalArgumentException("Bill ID cannot be empty");
        }

        Objects.requireNonNull(
                scheduledAt,
                "Scheduled time cannot be null"
        );

        this.id = id;
        this.billId = billId;
        this.scheduledAt = scheduledAt;
        this.status = ScheduleStatus.ACTIVE;
    }

    public void complete() {
        validateActiveStatus();
        this.status = ScheduleStatus.COMPLETED;
    }

    public void fail() {
        validateActiveStatus();
        this.status = ScheduleStatus.FAILED;
    }

    public void cancel() {
        validateActiveStatus();
        this.status = ScheduleStatus.CANCELLED;
    }

    public boolean isExecutable(LocalDateTime now) {
        Objects.requireNonNull(now, "Current time cannot be null");

        return status == ScheduleStatus.ACTIVE && !scheduledAt.isAfter(now);
    }

    private void validateActiveStatus() {
        if (status != ScheduleStatus.ACTIVE) {
            throw new IllegalStateException("Only active schedules can change their status");
        }
    }

    public String getId() {
        return id;
    }

    public String getBillId() {
        return billId;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public ScheduleStatus getStatus() {
        return status;
    }
}
