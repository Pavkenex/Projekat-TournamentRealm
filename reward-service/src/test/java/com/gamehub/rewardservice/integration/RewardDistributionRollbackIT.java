package com.gamehub.rewardservice.integration;

import com.gamehub.rewardservice.client.TournamentServiceClient;
import com.gamehub.rewardservice.dto.CreateWalletRequest;
import com.gamehub.rewardservice.dto.DistributeRewardRequest;
import com.gamehub.rewardservice.dto.InitializeRewardRequest;
import com.gamehub.rewardservice.dto.RewardResponse;
import com.gamehub.rewardservice.entity.Reward;
import com.gamehub.rewardservice.entity.RewardDistribution;
import com.gamehub.rewardservice.entity.Wallet;
import com.gamehub.rewardservice.exception.WalletException;
import com.gamehub.rewardservice.repository.RewardDistributionRepository;
import com.gamehub.rewardservice.repository.RewardRepository;
import com.gamehub.rewardservice.repository.TransactionRepository;
import com.gamehub.rewardservice.repository.WalletRepository;
import com.gamehub.rewardservice.service.RewardService;
import com.gamehub.rewardservice.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * Integration test to verify transaction rollback on mid-distribution failure.
 * Tests that if distribution fails after wallet update, the entire transaction 
 * (including wallet balance change and transaction record) is rolled back.
 */
@SpringBootTest
@ActiveProfiles("test")
class RewardDistributionRollbackIT {

    @Autowired
    private RewardService rewardService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private RewardRepository rewardRepository;

    @SpyBean
    private RewardDistributionRepository rewardDistributionRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransactionRepository transactionRepository;

        @MockBean
        private TournamentServiceClient tournamentServiceClient;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        rewardDistributionRepository.deleteAll();
        rewardRepository.deleteAll();
        walletRepository.deleteAll();
                when(tournamentServiceClient.isWinnerPlayer(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong()))
                                .thenReturn(true);
    }

    @Test
    void shouldRollbackWalletUpdateWhenDistributionRecordFails() {
        // Given - create wallet and reward
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(1L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        // Record initial state
        Wallet initialWallet = walletRepository.findByPlayerId(1L).orElseThrow();
        BigDecimal initialBalance = initialWallet.getBalance();
        int initialTransactionCount = transactionRepository.findByWalletId(initialWallet.getId()).size();

        // Simulate failure when saving distribution record (after wallet update)
        doThrow(new RuntimeException("Simulated DB failure during distribution save"))
                .when(rewardDistributionRepository).save(any(RewardDistribution.class));

        // When - attempt distribution (should fail mid-transaction)
        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);

        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Simulated DB failure");

        // Then - verify complete rollback occurred
        
        // 1. Wallet balance should remain unchanged (rollback of wallet credit)
        Wallet walletAfterFailure = walletRepository.findByPlayerId(1L).orElseThrow();
        assertThat(walletAfterFailure.getBalance())
                .isEqualByComparingTo(initialBalance)
                .as("Wallet balance should be rolled back to initial state");

        // 2. No transaction record should exist (rollback of transaction creation)
        assertThat(transactionRepository.findByWalletId(walletAfterFailure.getId()))
                .hasSize(initialTransactionCount)
                .as("Transaction records should be rolled back");

        // 3. No distribution record should exist
        assertThat(rewardDistributionRepository.findByRewardId(reward.getId()))
                .hasSize(0)
                .as("Distribution record should not exist after rollback");

        // 4. Reward should not be marked as distributed (rollback of reward flag)
        Reward rewardAfterFailure = rewardRepository.findById(reward.getId()).orElseThrow();
        assertThat(rewardAfterFailure.isDistributed())
                .isFalse()
                .as("Reward distributed flag should be rolled back");
    }

    @Test
    void shouldRollbackOnConstraintViolation() {
        // Given - create wallet and reward, distribute once successfully
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(1L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);
        
        // First distribution succeeds
        rewardService.distributeReward(distributeRequest);

        // Record state after first distribution
        Wallet walletAfterFirst = walletRepository.findByPlayerId(1L).orElseThrow();
        BigDecimal balanceAfterFirst = walletAfterFirst.getBalance();
        int transactionCountAfterFirst = transactionRepository.findByWalletId(walletAfterFirst.getId()).size();

        // When - attempt duplicate distribution (should fail due to unique constraint or distributed flag)
        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("already distributed");

        // Then - verify no state changes occurred from failed attempt
        
        // 1. Balance unchanged from failed attempt
        Wallet walletAfterFailure = walletRepository.findByPlayerId(1L).orElseThrow();
        assertThat(walletAfterFailure.getBalance())
                .isEqualByComparingTo(balanceAfterFirst)
                .as("Balance should not change from failed distribution attempt");

        // 2. Transaction count unchanged
        assertThat(transactionRepository.findByWalletId(walletAfterFailure.getId()))
                .hasSize(transactionCountAfterFirst)
                .as("No new transactions should be created from failed attempt");

        // 3. Still only one distribution record
        assertThat(rewardDistributionRepository.findByRewardId(reward.getId()))
                .hasSize(1)
                .as("Should still have exactly one distribution record");
    }
}
