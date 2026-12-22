
package com.billpayment.domain.result;

public class PaymentResult {

    private final String billId;
    private final boolean successful;
    private final String message;
    private final String transactionId;

    private PaymentResult(
            String billId,
            boolean successful,
            String message,
            String transactionId
    ) {
        if (billId == null || billId.isBlank()) {
            throw new IllegalArgumentException("Bill ID cannot be empty");
        }

        this.billId = billId;
        this.successful = successful;
        this.message = message;
        this.transactionId = transactionId;
    }

    public static PaymentResult success(
            String billId,
            String transactionId
    ) {
        return new PaymentResult(
                billId,
                true,
                "Payment successful",
                transactionId
        );
    }

    public static PaymentResult failure(
            String billId,
            String reason
    ) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Failure reason cannot be empty");
        }

        return new PaymentResult(
                billId,
                false,
                reason,
                null
        );
    }

    public String getBillId() {
        return billId;
    }

    public boolean isSuccessful() {
        return successful;
    }

    public String getMessage() {
        return message;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
