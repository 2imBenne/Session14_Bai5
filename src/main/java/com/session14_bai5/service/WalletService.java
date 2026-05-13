package com.session14_bai5.service;

import com.session14_bai5.model.Wallet;
import com.session14_bai5.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class WalletService {
    private final WalletRepository walletRepository;

    @Transactional
    public void deposit(Long walletId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền nạp phải lớn hơn 0!");
        }
        Wallet wallet = walletRepository.findById(walletId)
                .orElseGet(() -> {
                    Wallet newWallet = new Wallet();
                    newWallet.setId(walletId);
                    newWallet.setBalance(BigDecimal.ZERO);
                    return walletRepository.save(newWallet);
                });
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);
    }

    public Wallet getWallet(Long walletId) {
        return walletRepository.findById(walletId).orElse(null);
    }
}
