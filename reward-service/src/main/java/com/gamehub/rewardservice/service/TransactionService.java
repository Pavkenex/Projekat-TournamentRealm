package com.gamehub.rewardservice.service;

import com.gamehub.rewardservice.dto.TransactionResponse;
import com.gamehub.rewardservice.entity.Transaction;
import com.gamehub.rewardservice.entity.TransactionType;
import com.gamehub.rewardservice.entity.Wallet;
import com.gamehub.rewardservice.repository.TransactionRepository;
import com.gamehub.rewardservice.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;

    @Transactional
    public void creditWallet(Long walletId, BigDecimal amount, String description) {
        log.info("Crediting wallet {} with amount: {}", walletId, amount);
        
        // Update wallet balance
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new IllegalStateException("Wallet not found: " + walletId));
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);
        
        // Record transaction
        Transaction transaction = new Transaction(
                walletId,
                amount,
                TransactionType.CREDIT,
                description
        );
        transactionRepository.save(transaction);
        
        log.info("Wallet credited successfully");
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getWalletTransactions(Long walletId) {
        return transactionRepository.findByWalletId(walletId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getWalletId(),
                transaction.getAmount(),
                transaction.getType(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}
