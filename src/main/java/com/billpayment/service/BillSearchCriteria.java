
package com.billpayment.service;

import com.billpayment.domain.enums.BillStatus;

public class BillSearchCriteria {

    private final String id;
    private final String name;
    private final String provider;
    private final String description;
    private final Long amount;
    private final BillStatus status;

    public BillSearchCriteria(
            String id,
            String name,
            String provider,
            String description,
            Long amount,
            BillStatus status
    ) {
        this.id = id;
        this.name = name;
        this.provider = provider;
        this.description = description;
        this.amount = amount;
        this.status = status;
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

    public Long getAmount() {
        return amount;
    }

    public BillStatus getStatus() {
        return status;
    }
}
