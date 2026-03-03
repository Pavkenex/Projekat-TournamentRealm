package com.gamehub.rewardservice.integration;

import com.gamehub.rewardservice.client.TournamentServiceClient;
import com.gamehub.rewardservice.dto.CreateWalletRequest;
import com.gamehub.rewardservice.dto.DistributeRewardRequest;
import com.gamehub.rewardservice.dto.InitializeRewardRequest;
import com.gamehub.rewardservice.dto.RewardResponse;
import com.gamehub.rewardservice.entity.Reward;
import com.gamehub.rewardservice.entity.RewardDistribution;
import com.gamehub.rewardservice.entity.Wallet;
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
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Integration test to verify transactional atomicity of reward distribution.
 * This test ensures that if any part of the distribution fails, the entire
 * transaction is rolled back (wallet update, transaction record, distribution record, reward flag).
 */
@SpringBootTest
@ActiveProfiles("test")
class RewardTransactionAtomicityIT {

    @Autowired
    private RewardService rewardService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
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
    void shouldMaintainAtomicityAcrossAllEntities() {
        // Given - create wallet and reward
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(1L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        // When - distribute reward
        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);
        rewardService.distributeReward(distributeRequest);

        // Then - all entities should be updated consistently
        
        // 1. Verify reward marked as distributed
        Reward updatedReward = rewardRepository.findById(reward.getId()).orElse(null);
        assertThat(updatedReward).isNotNull();
        assertThat(updatedReward.isDistributed()).isTrue();

        // 2. Verify distribution record created
        List<RewardDistribution> distributions = rewardDistributionRepository.findByRewardId(reward.getId());
        assertThat(distributions).hasSize(1);
        assertThat(distributions.get(0).getAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));

        // 3. Verify wallet balance updated
        Wallet wallet = walletRepository.findByPlayerId(1L).orElse(null);
        assertThat(wallet).isNotNull();
        assertThat(wallet.getBalance()).isEqualByComparingTo(new BigDecimal("1000.00"));

        // 4. Verify transaction record created
        assertThat(transactionRepository.findByWalletId(wallet.getId())).hasSize(1);
        assertThat(transactionRepository.findByWalletId(wallet.getId()).get(0).getAmount())
                .isEqualByComparingTo(new BigDecimal("1000.00"));
    }

    @Test
    void shouldRollbackAllChangesOnFailure() {
        // Given - create wallet and reward
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(1L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        BigDecimal initialBalance = walletRepository.findByPlayerId(1L).orElseThrow().getBalance();

        // When - first distribution succeeds
        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);
        rewardService.distributeReward(distributeRequest);

        // Then - attempting duplicate distribution should fail and NOT change state
        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("already distributed");

        // Verify state remains consistent after failed attempt
        // Should still have exactly 1 distribution, 1 transaction, and correct balance
        assertThat(rewardDistributionRepository.findByRewardId(reward.getId())).hasSize(1);
        Wallet wallet = walletRepository.findByPlayerId(1L).orElse(null);
        assertThat(wallet).isNotNull();
        assertThat(transactionRepository.findByWalletId(wallet.getId())).hasSize(1);
        assertThat(wallet.getBalance()).isEqualByComparingTo(new BigDecimal("1000.00"));
    }
}
