package com.gamehub.tournamentservice.client.fallback;

import com.gamehub.tournamentservice.client.RewardServiceClient;
import com.gamehub.tournamentservice.client.dto.DistributeRewardRequest;
import com.gamehub.tournamentservice.client.dto.InitializeRewardRequest;
import com.gamehub.tournamentservice.client.dto.RewardResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class RewardServiceClientFallback implements RewardServiceClient {

    @Override
    public RewardResponse initializeReward(InitializeRewardRequest request) {
        log.warn("RewardService fallback activated for tournament {}", request.getTournamentId());
        return new RewardResponse();
    }

    @Override
    public void distributeReward(DistributeRewardRequest request) {
        log.warn("RewardService fallback activated for reward distribution {}", request.getRewardId());
    }
}
