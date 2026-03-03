package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.PlayerRegistrationRequest;
import com.gamehub.playerservice.dto.PlayerResponse;
import com.gamehub.playerservice.dto.PlayerStatsResponse;
import com.gamehub.playerservice.dto.UpdateStatsRequest;
import com.gamehub.playerservice.entity.PlayerStats;
import com.gamehub.playerservice.repository.PlayerStatsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlayerStatsServiceTest {

    @Autowired
    private PlayerStatsService playerStatsService;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private PlayerStatsRepository playerStatsRepository;

    private Long playerId;

    @BeforeEach
    void setUp() {
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("statsPlayer");
        request.setEmail("stats@example.com");
        request.setPassword("password");
        PlayerResponse player = playerService.registerPlayer(request);
        playerId = player.getId();
    }

    @Test
    void shouldGetPlayerStats() {
        // When
        PlayerStatsResponse response = playerStatsService.getStatsByPlayerId(playerId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getPlayerId()).isEqualTo(playerId);
        assertThat(response.getMatchesPlayed()).isEqualTo(0);
        assertThat(response.getRankPoints()).isEqualTo(1000);
    }

    @Test
    void shouldUpdateStatsAfterWinAndRecalculateRank() {
        // Given
        UpdateStatsRequest request = new UpdateStatsRequest();
        request.setPlayerId(playerId);
        request.setWon(true);
        request.setKills(10);
        request.setDeaths(3);

        // When
        PlayerStatsResponse response = playerStatsService.updateStats(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getMatchesPlayed()).isEqualTo(1);
        assertThat(response.getWins()).isEqualTo(1);
        assertThat(response.getLosses()).isEqualTo(0);
        assertThat(response.getTotalKills()).isEqualTo(10);
        assertThat(response.getTotalDeaths()).isEqualTo(3);
        // Rank points should increase on win: 1000 + 25 (base win) + 10 (kills) - 3 (deaths) = 1032
        assertThat(response.getRankPoints()).isEqualTo(1032);
    }

    @Test
    void shouldUpdateStatsAfterLossAndRecalculateRank() {
        // Given
        UpdateStatsRequest request = new UpdateStatsRequest();
        request.setPlayerId(playerId);
        request.setWon(false);
        request.setKills(5);
        request.setDeaths(8);

        // When
        PlayerStatsResponse response = playerStatsService.updateStats(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getMatchesPlayed()).isEqualTo(1);
        assertThat(response.getWins()).isEqualTo(0);
        assertThat(response.getLosses()).isEqualTo(1);
        assertThat(response.getTotalKills()).isEqualTo(5);
        assertThat(response.getTotalDeaths()).isEqualTo(8);
        // Rank points should decrease on loss: 1000 - 15 (base loss) + 5 (kills) - 8 (deaths) = 982
        assertThat(response.getRankPoints()).isEqualTo(982);
    }

    @Test
    void shouldMaintainMinimumRankPoints() {
        // Given - apply multiple losses to try to go below minimum
        for (int i = 0; i < 50; i++) {
            UpdateStatsRequest request = new UpdateStatsRequest();
            request.setPlayerId(playerId);
            request.setWon(false);
            request.setKills(0);
            request.setDeaths(10);
            playerStatsService.updateStats(request);
        }

        // When
        PlayerStatsResponse response = playerStatsService.getStatsByPlayerId(playerId);

        // Then - rank should not go below 0
        assertThat(response.getRankPoints()).isGreaterThanOrEqualTo(0);
    }
}
