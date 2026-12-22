
package com.billpayment.repository.impl;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.model.Bill;
import com.billpayment.repository.BillRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryBillRepository implements BillRepository {

    private final Map<String, Bill> bills = new HashMap<>();

    @Override
    public Optional<Bill> findById(String id) {
        return Optional.ofNullable(bills.get(id));
    }

    @Override
    public List<Bill> findAll() {
        return new ArrayList<>(bills.values());
    }

    @Override
    public List<Bill> findByStatus(BillStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }

        return bills.values()
                .stream()
                .filter(bill -> bill.getStatus() == status)
                .toList();
    }

    @Override
    public void save(Bill bill) {
        if (bill == null) {
            throw new IllegalArgumentException("Bill cannot be null");
        }

        bills.put(bill.getId(), bill);
    }

    @Override
    public void deleteById(String id) {
        bills.remove(id);
    }

    @Override
    public boolean existsById(String id) {
        return bills.containsKey(id);
    }
}
