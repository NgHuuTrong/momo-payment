
package com.billpayment.repository.impl;

import com.billpayment.domain.model.Transaction;
import com.billpayment.repository.TransactionRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryTransactionRepository implements TransactionRepository {

    private final Map<String, Transaction> transactions = new LinkedHashMap<>();

    @Override
    public void save(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null");
        }

        transactions.put(transaction.getId(), transaction);
    }

    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(transactions.values());
    }

    @Override
    public List<Transaction> findByReferenceId(String referenceId) {
        if (referenceId == null || referenceId.isBlank()) {
            throw new IllegalArgumentException("Reference ID cannot be null or blank");
        }

        return transactions.values()
                .stream()
                .filter(transaction ->
                        referenceId.equals(transaction.getReferenceId()))
                .toList();
    }
}
