package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.PlayerStatsResponse;
import com.gamehub.playerservice.dto.UpdateStatsRequest;
import com.gamehub.playerservice.entity.PlayerStats;
import com.gamehub.playerservice.exception.PlayerNotFoundException;
import com.gamehub.playerservice.repository.PlayerRepository;
import com.gamehub.playerservice.repository.PlayerStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerStatsService {

    private static final int WIN_RANK_POINTS = 25;
    private static final int LOSS_RANK_PENALTY = 15;
    private static final int KILL_RANK_POINTS = 1;
    private static final int DEATH_RANK_PENALTY = 1;
    private static final int MIN_RANK_POINTS = 0;

    private final PlayerStatsRepository playerStatsRepository;
    private final PlayerRepository playerRepository;

    public PlayerStatsService(PlayerStatsRepository playerStatsRepository, PlayerRepository playerRepository) {
        this.playerStatsRepository = playerStatsRepository;
        this.playerRepository = playerRepository;
    }

    public PlayerStatsResponse getStatsByPlayerId(Long playerId) {
        // Verify player exists
        if (!playerRepository.existsById(playerId)) {
            throw new PlayerNotFoundException(playerId);
        }

        PlayerStats stats = playerStatsRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalStateException("Stats not found for player: " + playerId));

        return mapToResponse(stats);
    }

    @Transactional
    public PlayerStatsResponse updateStats(UpdateStatsRequest request) {
        // Verify player exists
        if (!playerRepository.existsById(request.getPlayerId())) {
            throw new PlayerNotFoundException(request.getPlayerId());
        }

        PlayerStats stats = playerStatsRepository.findByPlayerId(request.getPlayerId())
                .orElseThrow(() -> new IllegalStateException("Stats not found for player: " + request.getPlayerId()));

        // Update match counts
        stats.setMatchesPlayed(stats.getMatchesPlayed() + 1);
        
        if (request.getWon()) {
            stats.setWins(stats.getWins() + 1);
        } else {
            stats.setLosses(stats.getLosses() + 1);
        }

        // Update kill/death counts
        stats.setTotalKills(stats.getTotalKills() + request.getKills());
        stats.setTotalDeaths(stats.getTotalDeaths() + request.getDeaths());

        // Recalculate rank points
        int rankChange = calculateRankChange(request.getWon(), request.getKills(), request.getDeaths());
        int newRankPoints = stats.getRankPoints() + rankChange;
        
        // Ensure rank points don't go below minimum
        stats.setRankPoints(Math.max(newRankPoints, MIN_RANK_POINTS));

        PlayerStats updatedStats = playerStatsRepository.save(stats);

        return mapToResponse(updatedStats);
    }

    /**
     * Deterministic rank calculation algorithm:
     * - Win: +25 base points
     * - Loss: -15 base points
     * - Each kill: +1 point
     * - Each death: -1 point
     */
    private int calculateRankChange(boolean won, int kills, int deaths) {
        int basePoints = won ? WIN_RANK_POINTS : -LOSS_RANK_PENALTY;
        int killPoints = kills * KILL_RANK_POINTS;
        int deathPenalty = deaths * DEATH_RANK_PENALTY;
        
        return basePoints + killPoints - deathPenalty;
    }

    private PlayerStatsResponse mapToResponse(PlayerStats stats) {
        PlayerStatsResponse response = new PlayerStatsResponse();
        response.setId(stats.getId());
        response.setPlayerId(stats.getPlayerId());
        response.setMatchesPlayed(stats.getMatchesPlayed());
        response.setWins(stats.getWins());
        response.setLosses(stats.getLosses());
        response.setTotalKills(stats.getTotalKills());
        response.setTotalDeaths(stats.getTotalDeaths());
        response.setRankPoints(stats.getRankPoints());
        return response;
    }
}
