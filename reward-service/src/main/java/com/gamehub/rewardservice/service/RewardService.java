package com.gamehub.rewardservice.service;

import com.gamehub.rewardservice.client.TournamentServiceClient;
import com.gamehub.rewardservice.dto.DistributeRewardRequest;
import com.gamehub.rewardservice.dto.InitializeRewardRequest;
import com.gamehub.rewardservice.dto.RewardResponse;
import com.gamehub.rewardservice.entity.Reward;
import com.gamehub.rewardservice.entity.RewardDistribution;
import com.gamehub.rewardservice.entity.Wallet;
import com.gamehub.rewardservice.exception.WalletException;
import com.gamehub.rewardservice.repository.RewardDistributionRepository;
import com.gamehub.rewardservice.repository.RewardRepository;
import com.gamehub.rewardservice.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class RewardService {

    private final RewardRepository rewardRepository;
    private final RewardDistributionRepository rewardDistributionRepository;
    private final WalletRepository walletRepository;
    private final TransactionService transactionService;
    private final TournamentServiceClient tournamentServiceClient;

    @Transactional
    public RewardResponse initializeReward(InitializeRewardRequest request) {
        log.info("Initializing reward for tournament: {}", request.getTournamentId());

        Reward existing = rewardRepository.findByTournamentId(request.getTournamentId()).orElse(null);
        if (existing != null) {
            return toResponse(existing);
        }

        Reward reward = new Reward(request.getTournamentId(), request.getTotalAmount());
        reward = rewardRepository.save(reward);
        
        log.info("Reward initialized with ID: {}", reward.getId());
        return toResponse(reward);
    }

    @Transactional
    public void distributeReward(DistributeRewardRequest request) {
        log.info("Distributing reward {} to winner {}", request.getRewardId(), request.getWinnerId());
        
        // 1. Fetch reward with pessimistic write lock to prevent concurrent distributions (race-safe)
        Reward reward = rewardRepository.findByIdWithLock(request.getRewardId())
                .orElseThrow(() -> new WalletException("Reward not found: " + request.getRewardId()));
        
        // Idempotency check: verify reward not already distributed
        if (reward.isDistributed()) {
            throw new WalletException("Reward already distributed for reward: " + request.getRewardId());
        }

        // Validate winner with tournament service before payout
        try {
            Boolean winner = tournamentServiceClient.isWinnerPlayer(reward.getTournamentId(), request.getWinnerId());
            if (!Boolean.TRUE.equals(winner)) {
                throw new WalletException("Provided player is not the tournament winner");
            }
        } catch (WalletException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new WalletException("Unable to validate winner with tournament service");
        }
        
        // 2. Verify wallet exists for winner
        Wallet wallet = walletRepository.findByPlayerId(request.getWinnerId())
                .orElseThrow(() -> new WalletException("Wallet not found for player: " + request.getWinnerId()));
        
        // 3. Credit wallet (creates transaction record)
        transactionService.creditWallet(
                wallet.getId(),
                reward.getTotalAmount(),
                "Tournament prize for tournament " + reward.getTournamentId()
        );
        
        // 4. Create distribution record (DB constraint ensures uniqueness on reward_id)
        RewardDistribution distribution = new RewardDistribution(
                reward.getId(),
                request.getWinnerId(),
                reward.getTotalAmount()
        );
        rewardDistributionRepository.save(distribution);
        
        // 5. Mark reward as distributed
        reward.setDistributed(true);
        rewardRepository.save(reward);
        
        log.info("Reward distributed successfully");
    }

    @Transactional(readOnly = true)
    public RewardResponse getRewardById(Long id) {
        Reward reward = rewardRepository.findById(id)
                .orElseThrow(() -> new WalletException("Reward not found: " + id));
        return toResponse(reward);
    }

    private RewardResponse toResponse(Reward reward) {
        return new RewardResponse(
                reward.getId(),
                reward.getTournamentId(),
                reward.getTotalAmount(),
                reward.isDistributed()
        );
    }
}
