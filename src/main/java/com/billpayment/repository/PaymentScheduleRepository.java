
package com.billpayment.repository;

import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.PaymentSchedule;

import java.util.List;
import java.util.Optional;

public interface PaymentScheduleRepository {

    Optional<PaymentSchedule> findById(String id);

    List<PaymentSchedule> findAll();

    List<PaymentSchedule> findByBillId(String billId);

    List<PaymentSchedule> findByStatus(ScheduleStatus status);

    void save(PaymentSchedule schedule);

    void deleteById(String id);

    void deleteByBillIdAndStatus(String billId, ScheduleStatus status);
}
