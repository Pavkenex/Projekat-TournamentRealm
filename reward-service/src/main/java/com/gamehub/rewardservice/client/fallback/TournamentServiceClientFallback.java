package com.gamehub.rewardservice.client.fallback;

import com.gamehub.rewardservice.client.TournamentServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TournamentServiceClientFallback implements TournamentServiceClient {

    @Override
    public Boolean isWinnerPlayer(Long tournamentId, Long playerId) {
        log.warn("TournamentService fallback activated for tournament {} player {}", tournamentId, playerId);
        return false;
    }
}
