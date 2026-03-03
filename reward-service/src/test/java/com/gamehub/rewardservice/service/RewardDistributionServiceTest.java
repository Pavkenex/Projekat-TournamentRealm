package com.gamehub.rewardservice.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RewardDistributionServiceTest {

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
    void shouldInitializeReward() {
        // Given
        InitializeRewardRequest request = new InitializeRewardRequest();
        request.setTournamentId(100L);
        request.setTotalAmount(new BigDecimal("1000.00"));

        // When
        RewardResponse response = rewardService.initializeReward(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getTournamentId()).isEqualTo(100L);
        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(response.isDistributed()).isFalse();

        // Verify reward exists in database
        Reward savedReward = rewardRepository.findById(response.getId()).orElse(null);
        assertThat(savedReward).isNotNull();
        assertThat(savedReward.isDistributed()).isFalse();
    }

    @Test
    void shouldDistributeRewardToWinner() {
        // Given - create wallet and reward
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(1L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        // When
        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);
        rewardService.distributeReward(distributeRequest);

        // Then - verify reward is marked as distributed
        Reward updatedReward = rewardRepository.findById(reward.getId()).orElse(null);
        assertThat(updatedReward).isNotNull();
        assertThat(updatedReward.isDistributed()).isTrue();

        // Verify distribution record created
        List<RewardDistribution> distributions = rewardDistributionRepository.findByRewardId(reward.getId());
        assertThat(distributions).hasSize(1);
        assertThat(distributions.get(0).getPlayerId()).isEqualTo(1L);
        assertThat(distributions.get(0).getAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));

        // Verify wallet balance updated
        Wallet wallet = walletRepository.findByPlayerId(1L).orElse(null);
        assertThat(wallet).isNotNull();
        assertThat(wallet.getBalance()).isEqualByComparingTo(new BigDecimal("1000.00"));

        // Verify transaction recorded
        assertThat(transactionRepository.findByWalletId(wallet.getId())).hasSize(1);
    }

    @Test
    void shouldPreventDuplicateDistribution() {
        // Given - create wallet and reward, then distribute once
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
        rewardService.distributeReward(distributeRequest);

        // When / Then - attempt to distribute again should fail
        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(com.gamehub.rewardservice.exception.WalletException.class)
                .hasMessageContaining("already distributed");
    }

    @Test
    void shouldThrowExceptionWhenWalletDoesNotExist() {
        // Given
        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(400L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(999L); // Non-existent wallet

        // When / Then
        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(com.gamehub.rewardservice.exception.WalletException.class)
                .hasMessageContaining("Wallet not found");
    }

    @Test
    void shouldRejectDistributionWhenPlayerIsNotTournamentWinner() {
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(55L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        when(tournamentServiceClient.isWinnerPlayer(55L, 1L)).thenReturn(false);

        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);

        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(com.gamehub.rewardservice.exception.WalletException.class)
                .hasMessageContaining("not the tournament winner");
    }

    @Test
    void shouldRejectDistributionWhenWinnerVerificationServiceIsUnavailable() {
        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setPlayerId(1L);
        walletService.createWallet(walletRequest);

        InitializeRewardRequest rewardRequest = new InitializeRewardRequest();
        rewardRequest.setTournamentId(56L);
        rewardRequest.setTotalAmount(new BigDecimal("1000.00"));
        RewardResponse reward = rewardService.initializeReward(rewardRequest);

        when(tournamentServiceClient.isWinnerPlayer(56L, 1L)).thenThrow(new RuntimeException("downstream failure"));

        DistributeRewardRequest distributeRequest = new DistributeRewardRequest();
        distributeRequest.setRewardId(reward.getId());
        distributeRequest.setWinnerId(1L);

        assertThatThrownBy(() -> rewardService.distributeReward(distributeRequest))
                .isInstanceOf(com.gamehub.rewardservice.exception.WalletException.class)
                .hasMessageContaining("Unable to validate winner");
    }
}
