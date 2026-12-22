
package com.billpayment.repository;

import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.model.Bill;

import java.util.List;
import java.util.Optional;

public interface BillRepository {

    Optional<Bill> findById(String id);

    List<Bill> findAll();

    List<Bill> findByStatus(BillStatus status);

    void save(Bill bill);

    void deleteById(String id);

    boolean existsById(String id);
}
