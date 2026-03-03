package com.gamehub.tournamentservice.client.fallback;

import com.gamehub.tournamentservice.client.PlayerServiceClient;
import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
import com.gamehub.tournamentservice.client.dto.UpdatePlayerStatsRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PlayerServiceClientFallback implements PlayerServiceClient {

    @Override
    public TeamLookupResponse getTeamById(Long id) {
        log.warn("PlayerService fallback activated for team lookup {}", id);
        return null;
    }

    @Override
    public void updatePlayerStats(UpdatePlayerStatsRequest request) {
        log.warn("PlayerService fallback activated for stats update player {}", request.getPlayerId());
    }
}
