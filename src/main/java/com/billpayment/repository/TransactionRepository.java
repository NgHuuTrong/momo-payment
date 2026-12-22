
package com.billpayment.repository;

import com.billpayment.domain.model.Transaction;

import java.util.List;

public interface TransactionRepository {

    void save(Transaction transaction);

    List<Transaction> findAll();

    List<Transaction> findByReferenceId(String referenceId);
}
