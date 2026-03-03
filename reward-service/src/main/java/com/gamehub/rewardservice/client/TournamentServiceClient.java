package com.gamehub.rewardservice.client;

import com.gamehub.rewardservice.client.fallback.TournamentServiceClientFallback;
import com.gamehub.rewardservice.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "tournament-service", url = "${clients.tournament-service.url:http://localhost:8082}", configuration = FeignConfig.class, fallback = TournamentServiceClientFallback.class)
public interface TournamentServiceClient {

    @GetMapping("/api/tournaments/{id}/winner/player/{playerId}")
    Boolean isWinnerPlayer(@PathVariable("id") Long tournamentId, @PathVariable("playerId") Long playerId);
}
