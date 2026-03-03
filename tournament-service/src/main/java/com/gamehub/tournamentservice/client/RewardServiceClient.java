package com.gamehub.tournamentservice.client;

import com.gamehub.tournamentservice.client.dto.DistributeRewardRequest;
import com.gamehub.tournamentservice.client.dto.InitializeRewardRequest;
import com.gamehub.tournamentservice.client.dto.RewardResponse;
import com.gamehub.tournamentservice.client.fallback.RewardServiceClientFallback;
import com.gamehub.tournamentservice.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "reward-service", url = "${clients.reward-service.url:http://localhost:8083}", configuration = FeignConfig.class, fallback = RewardServiceClientFallback.class)
public interface RewardServiceClient {

    @PostMapping("/api/rewards")
    RewardResponse initializeReward(@RequestBody InitializeRewardRequest request);

    @PostMapping("/api/rewards/distribute")
    void distributeReward(@RequestBody DistributeRewardRequest request);
}
