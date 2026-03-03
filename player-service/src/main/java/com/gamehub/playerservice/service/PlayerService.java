package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.PlayerRegistrationRequest;
import com.gamehub.playerservice.dto.PlayerResponse;
import com.gamehub.playerservice.entity.Player;
import com.gamehub.playerservice.entity.PlayerStats;
import com.gamehub.playerservice.exception.PlayerNotFoundException;
import com.gamehub.playerservice.repository.PlayerRepository;
import com.gamehub.playerservice.repository.PlayerStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerStatsRepository playerStatsRepository;

    public PlayerService(PlayerRepository playerRepository, PlayerStatsRepository playerStatsRepository) {
        this.playerRepository = playerRepository;
        this.playerStatsRepository = playerStatsRepository;
    }

    @Transactional
    public PlayerResponse registerPlayer(PlayerRegistrationRequest request) {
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

    public PlayerResponse getPlayerById(Long id) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> new PlayerNotFoundException(id));
        return mapToResponse(player);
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
