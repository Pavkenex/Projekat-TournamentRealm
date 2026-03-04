package com.gamehub.rewardservice.controller;

import com.gamehub.rewardservice.dto.CreateWalletRequest;
import com.gamehub.rewardservice.dto.TransactionResponse;
import com.gamehub.rewardservice.dto.WalletResponse;
import com.gamehub.rewardservice.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        WalletResponse response = walletService.createWallet(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/player/{playerId}")
    public ResponseEntity<WalletResponse> getWalletByPlayerId(@PathVariable("playerId") Long playerId) {
        WalletResponse response = walletService.getWalletByPlayerId(playerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/player/{playerId}/transactions")
    public ResponseEntity<List<TransactionResponse>> getWalletTransactions(@PathVariable("playerId") Long playerId) {
        List<TransactionResponse> transactions = walletService.getWalletTransactions(playerId);
        return ResponseEntity.ok(transactions);
    }
}
