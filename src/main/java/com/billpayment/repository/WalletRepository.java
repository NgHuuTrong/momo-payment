
package com.billpayment.repository;

import com.billpayment.domain.model.Wallet;

import java.util.Optional;

public interface WalletRepository {

    Optional<Wallet> findById(String id);

    void save(Wallet wallet);
}
