
package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.Bill;
import com.billpayment.exception.BusinessException;
import com.billpayment.exception.ResourceNotFoundException;
import com.billpayment.repository.BillRepository;
import com.billpayment.repository.PaymentScheduleRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class BillService {

    private final BillRepository billRepository;
    private final PaymentScheduleRepository scheduleRepository;

    public BillService(
            BillRepository billRepository,
            PaymentScheduleRepository scheduleRepository
    ) {
        this.billRepository = billRepository;
        this.scheduleRepository = scheduleRepository;
    }

    public Bill createBill(
            String name,
            String provider,
            String description,
            long amount,
            LocalDateTime dueDate
    ) {
        Bill bill = new Bill(
                UUID.randomUUID().toString(),
                name,
                provider,
                description,
                amount,
                dueDate
        );

        billRepository.save(bill);
        return bill;
    }

    public Bill getBillById(String billId) {
        return findBill(billId);
    }

    public List<Bill> getAllBills() {
        return billRepository.findAll();
    }

    public Bill updateBill(
            String billId,
            String name,
            String provider,
            String description,
            long amount,
            LocalDateTime dueDate
    ) {
        Bill bill = findBill(billId);
        ensurePending(bill);

        bill.updateDetails(
                name,
                provider,
                description,
                amount,
                dueDate
        );

        billRepository.save(bill);
        return bill;
    }

    public void cancelBill(String billId) {
        Bill bill = findBill(billId);
        ensurePending(bill);

        bill.cancel();

        // Cancelling a bill also cancels its active schedules.
        List<com.billpayment.domain.model.PaymentSchedule> schedules =
                scheduleRepository.findByBillId(billId);

        for (var schedule : schedules) {
            if (schedule.getStatus() == ScheduleStatus.ACTIVE) {
                schedule.cancel();
                scheduleRepository.save(schedule);
            }
        }

        billRepository.save(bill);
    }

    public void deleteBill(String billId) {
        Bill bill = findBill(billId);
        ensurePending(bill);

        // Delete ACTIVE schedules together with the pending bill.
        scheduleRepository.deleteByBillIdAndStatus(
                billId,
                ScheduleStatus.ACTIVE
        );

        billRepository.deleteById(billId);
    }

    public List<Bill> searchBills(BillSearchCriteria criteria) {
        if (criteria == null) {
            throw new IllegalArgumentException(
                    "Search criteria cannot be null"
            );
        }

        return billRepository.findAll()
                .stream()
                .filter(bill -> matchesText(
                        bill.getId(), criteria.getId()
                ))
                .filter(bill -> matchesText(
                        bill.getName(), criteria.getName()
                ))
                .filter(bill -> matchesText(
                        bill.getProvider(), criteria.getProvider()
                ))
                .filter(bill -> matchesText(
                        bill.getDescription(), criteria.getDescription()
                ))
                .filter(bill ->
                        criteria.getAmount() == null || bill.getAmount() == criteria.getAmount()
                )
                .filter(bill ->
                        criteria.getStatus() == null || bill.getStatus() == criteria.getStatus()
                )
                .toList();
    }

    private Bill findBill(String billId) {
        return billRepository.findById(billId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Bill not found: " + billId
                        )
                );
    }

    private void ensurePending(Bill bill) {
        if (bill.getStatus() != BillStatus.PENDING) {
            throw new BusinessException("Only pending bills can be modified or deleted");
        }
    }

    private boolean matchesText(String actual, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }

        return actual != null && actual.toLowerCase().contains(keyword.trim().toLowerCase());
    }
}
