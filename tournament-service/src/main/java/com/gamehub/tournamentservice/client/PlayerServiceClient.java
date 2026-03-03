package com.gamehub.tournamentservice.client;

import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
import com.gamehub.tournamentservice.client.dto.UpdatePlayerStatsRequest;
import com.gamehub.tournamentservice.client.fallback.PlayerServiceClientFallback;
import com.gamehub.tournamentservice.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "player-service", url = "${clients.player-service.url:http://localhost:8081}", configuration = FeignConfig.class, fallback = PlayerServiceClientFallback.class)
public interface PlayerServiceClient {

    @GetMapping("/api/teams/{id}")
    TeamLookupResponse getTeamById(@PathVariable("id") Long id);

    @PostMapping("/api/stats/update")
    void updatePlayerStats(@RequestBody UpdatePlayerStatsRequest request);
}
