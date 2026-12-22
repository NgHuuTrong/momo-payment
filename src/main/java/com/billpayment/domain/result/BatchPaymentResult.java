
package com.billpayment.domain.result;

import java.util.List;

public class BatchPaymentResult {

    private final List<PaymentResult> results;

    public BatchPaymentResult(List<PaymentResult> results) {
        if (results == null) {
            throw new IllegalArgumentException("Payment results cannot be null");
        }

        this.results = List.copyOf(results);
    }

    public List<PaymentResult> getResults() {
        return results;
    }

    public List<PaymentResult> getSuccessfulPayments() {
        return results.stream()
                .filter(PaymentResult::isSuccessful)
                .toList();
    }

    public List<PaymentResult> getFailedPayments() {
        return results.stream()
                .filter(result -> !result.isSuccessful())
                .toList();
    }

    public int getTotalCount() {
        return results.size();
    }

    public int getSuccessCount() {
        return (int) results.stream()
                .filter(PaymentResult::isSuccessful)
                .count();
    }

    public int getFailureCount() {
        return (int) results.stream()
                .filter(result -> !result.isSuccessful())
                .count();
    }
}
