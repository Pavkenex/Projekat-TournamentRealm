package com.gamehub.rewardservice.service;

import com.gamehub.rewardservice.dto.CreateWalletRequest;
import com.gamehub.rewardservice.dto.TransactionResponse;
import com.gamehub.rewardservice.dto.WalletResponse;
import com.gamehub.rewardservice.entity.Wallet;
import com.gamehub.rewardservice.exception.WalletException;
import com.gamehub.rewardservice.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionService transactionService;

    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        log.info("Creating wallet for player: {}", request.getPlayerId());
        
        // Check if wallet already exists
        if (walletRepository.existsByPlayerId(request.getPlayerId())) {
            throw new WalletException("Wallet already exists for player: " + request.getPlayerId());
        }

        Wallet wallet = new Wallet(request.getPlayerId());
        wallet = walletRepository.save(wallet);
        
        log.info("Wallet created successfully with ID: {}", wallet.getId());
        return toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletByPlayerId(Long playerId) {
        log.info("Fetching wallet for player: {}", playerId);
        Wallet wallet = walletRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new WalletException("Wallet not found for player: " + playerId));
        return toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getWalletTransactions(Long playerId) {
        log.info("Fetching transactions for player: {}", playerId);
        Wallet wallet = walletRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new WalletException("Wallet not found for player: " + playerId));
        return transactionService.getWalletTransactions(wallet.getId());
    }

    private WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getPlayerId(),
                wallet.getBalance()
        );
    }
}
