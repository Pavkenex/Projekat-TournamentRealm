package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.PlayerRegistrationRequest;
import com.gamehub.playerservice.dto.PlayerResponse;
import com.gamehub.playerservice.entity.Player;
import com.gamehub.playerservice.entity.PlayerStats;
import com.gamehub.playerservice.repository.PlayerRepository;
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
class PlayerRegistrationServiceTest {

    @Autowired
    private PlayerService playerService;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private PlayerStatsRepository playerStatsRepository;

    @BeforeEach
    void setUp() {
        playerStatsRepository.deleteAll();
        playerRepository.deleteAll();
    }

    @Test
    void shouldRegisterPlayerAndCreateInitialStats() {
        // Given
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("testPlayer");
        request.setEmail("test@example.com");
        request.setPassword("password123");

        // When
        PlayerResponse response = playerService.registerPlayer(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getUsername()).isEqualTo("testPlayer");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.isActive()).isTrue();

        // Verify player exists in database
        Player savedPlayer = playerRepository.findById(response.getId()).orElse(null);
        assertThat(savedPlayer).isNotNull();
        assertThat(savedPlayer.getUsername()).isEqualTo("testPlayer");

        // Verify initial stats created
        PlayerStats stats = playerStatsRepository.findByPlayerId(response.getId()).orElse(null);
        assertThat(stats).isNotNull();
        assertThat(stats.getMatchesPlayed()).isEqualTo(0);
        assertThat(stats.getWins()).isEqualTo(0);
        assertThat(stats.getLosses()).isEqualTo(0);
        assertThat(stats.getTotalKills()).isEqualTo(0);
        assertThat(stats.getTotalDeaths()).isEqualTo(0);
        assertThat(stats.getRankPoints()).isEqualTo(1000); // Initial rank points
    }

    @Test
    void shouldGetPlayerById() {
        // Given
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("testPlayer");
        request.setEmail("test@example.com");
        request.setPassword("password123");
        PlayerResponse registered = playerService.registerPlayer(request);

        // When
        PlayerResponse response = playerService.getPlayerById(registered.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(registered.getId());
        assertThat(response.getUsername()).isEqualTo("testPlayer");
    }
}
