package com.billpayment.service;

import com.billpayment.domain.model.Transaction;
import com.billpayment.repository.TransactionRepository;

import java.util.Comparator;
import java.util.List;

public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(
            TransactionRepository transactionRepository
    ) {
        this.transactionRepository = transactionRepository;
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Transaction::getTimestamp).reversed())
                .toList();
    }

    public List<Transaction> getTransactionsByReferenceId(
            String referenceId
    ) {
        return transactionRepository.findByReferenceId(referenceId);
    }
}
