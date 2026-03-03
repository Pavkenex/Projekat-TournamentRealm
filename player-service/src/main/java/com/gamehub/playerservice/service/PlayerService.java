package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.PlayerRegistrationRequest;
import com.gamehub.playerservice.dto.PlayerResponse;
import com.gamehub.playerservice.entity.Player;
import com.gamehub.playerservice.entity.PlayerStats;
import com.gamehub.playerservice.exception.PlayerNotFoundException;
import com.gamehub.playerservice.exception.ServiceUnavailableException;
import com.gamehub.playerservice.repository.PlayerRepository;
import com.gamehub.playerservice.repository.PlayerStatsRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerStatsRepository playerStatsRepository;

    @Transactional
    @Retry(name = "playerService", fallbackMethod = "registerPlayerFallback")
    public PlayerResponse registerPlayer(PlayerRegistrationRequest request) {
        log.debug("Registering player: {}", request.getUsername());
        // Create player entity
        Player player = new Player();
        player.setUsername(request.getUsername());
        player.setEmail(request.getEmail());
        player.setPassword(request.getPassword()); // In production, this should be hashed
        player.setRole("PLAYER");
        player.setActive(true);

        // Save player
        Player savedPlayer = playerRepository.save(player);

        // Create initial stats for player
        PlayerStats stats = new PlayerStats();
        stats.setPlayerId(savedPlayer.getId());
        stats.setMatchesPlayed(0);
        stats.setWins(0);
        stats.setLosses(0);
        stats.setTotalKills(0);
        stats.setTotalDeaths(0);
        stats.setRankPoints(1000); // Initial rank points

        playerStatsRepository.save(stats);

        // Map to response
        return mapToResponse(savedPlayer);
    }

    @CircuitBreaker(name = "playerService", fallbackMethod = "getPlayerByIdFallback")
    public PlayerResponse getPlayerById(Long id) {
        log.debug("Fetching player by id: {}", id);
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> new PlayerNotFoundException(id));
        return mapToResponse(player);
    }

    // Fallback methods
    private PlayerResponse registerPlayerFallback(PlayerRegistrationRequest request, Exception e) {
        log.error("Failed to register player {} after retries", request.getUsername(), e);
        throw new ServiceUnavailableException("Player registration temporarily unavailable. Please try again later.", e);
    }

    private PlayerResponse getPlayerByIdFallback(Long id, Exception e) {
        log.error("Failed to fetch player {} due to circuit breaker", id, e);
        // Preserve domain exceptions - re-throw them as-is
        if (e instanceof PlayerNotFoundException) {
            throw (PlayerNotFoundException) e;
        }
        throw new ServiceUnavailableException("Player service temporarily unavailable. Please try again later.", e);
    }

    private PlayerResponse mapToResponse(Player player) {
        PlayerResponse response = new PlayerResponse();
        response.setId(player.getId());
        response.setUsername(player.getUsername());
        response.setEmail(player.getEmail());
        response.setRole(player.getRole());
        response.setCreatedAt(player.getCreatedAt());
        response.setActive(player.getActive());
        return response;
    }
}
