
package com.billpayment.domain.model;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.DueDateCondition;

import java.time.LocalDateTime;
import java.util.Objects;

public class Bill {

    private final String id;

    private String name;
    private String provider;
    private String description;
    private long amount;
    private LocalDateTime dueDate;
    private BillStatus status;

    public Bill(
            String id,
            String name,
            String provider,
            String description,
            long amount,
            LocalDateTime dueDate
    ) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Bill ID cannot be empty");
        }

        this.id = id;
        this.status = BillStatus.PENDING;

        updateDetails(name, provider, description, amount, dueDate);
    }

    public void updateDetails(
            String name,
            String provider,
            String description,
            long amount,
            LocalDateTime dueDate
    ) {
        if (status != BillStatus.PENDING) {
            throw new IllegalStateException("Only pending bills can be updated");
        }

        validateDetails(name, provider, amount, dueDate);

        this.name = name.trim();
        this.provider = provider.trim();
        this.description = description == null ? "" : description.trim();
        this.amount = amount;
        this.dueDate = dueDate;
    }

    public void markAsPaid() {
        if (!isPayable()) {
            throw new IllegalStateException("Only pending bills can be paid");
        }

        this.status = BillStatus.PAID;
    }

    public void cancel() {
        if (status != BillStatus.PENDING) {
            throw new IllegalStateException("Only pending bills can be cancelled");
        }

        this.status = BillStatus.CANCELLED;
    }

    public boolean isPayable() {
        return status == BillStatus.PENDING;
    }

    public DueDateCondition getDueDateCondition(LocalDateTime now) {
        Objects.requireNonNull(now, "Current time cannot be null");

        if (status != BillStatus.PENDING) {
            throw new IllegalStateException(
                    "Due date condition is only available for pending bills"
            );
        }

        if (dueDate.toLocalDate().isBefore(now.toLocalDate())) {
            return DueDateCondition.OVERDUE;
        }

        if (dueDate.toLocalDate().isEqual(now.toLocalDate())) {
            return DueDateCondition.DUE_TODAY;
        }

        return DueDateCondition.UPCOMING;
    }

    private void validateDetails(
            String name,
            String provider,
            long amount,
            LocalDateTime dueDate
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Bill name cannot be empty");
        }

        if (provider == null || provider.isBlank()) {
            throw new IllegalArgumentException("Provider cannot be empty");
        }

        if (amount <= 0) {
            throw new IllegalArgumentException("Bill amount must be greater than zero");
        }

        Objects.requireNonNull(dueDate, "Due date cannot be null");
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getProvider() {
        return provider;
    }

    public String getDescription() {
        return description;
    }

    public long getAmount() {
        return amount;
    }

    public LocalDateTime getDueDate() {
        return dueDate;
    }

    public BillStatus getStatus() {
        return status;
    }
}
