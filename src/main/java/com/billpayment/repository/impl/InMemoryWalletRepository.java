
package com.billpayment.repository.impl;

import com.billpayment.domain.model.Wallet;
import com.billpayment.repository.WalletRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryWalletRepository implements WalletRepository {

    private final Map<String, Wallet> wallets = new HashMap<>();

    @Override
    public Optional<Wallet> findById(String id) {
        return Optional.ofNullable(wallets.get(id));
    }

    @Override
    public void save(Wallet wallet) {
        if (wallet == null) {
            throw new IllegalArgumentException("Wallet cannot be null");
        }

        wallets.put(wallet.getId(), wallet);
    }
}
