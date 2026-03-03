package com.gamehub.tournamentservice.integration;

import com.gamehub.tournamentservice.client.PlayerServiceClient;
import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
import com.gamehub.tournamentservice.client.dto.UpdatePlayerStatsRequest;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class TournamentToPlayerFeignIT {

    private static MockWebServer mockWebServer;

    @Autowired
    private PlayerServiceClient playerServiceClient;

    @BeforeAll
    static void beforeAll() throws Exception {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
    }

    @AfterAll
    static void afterAll() throws Exception {
        mockWebServer.shutdown();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("clients.player-service.url", () -> mockWebServer.url("/").toString());
    }

    @Test
    void shouldCallPlayerServiceTeamLookupAndStatsUpdate() throws Exception {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
            .addHeader("Content-Type", "application/json")
                .setBody("{\"id\":1,\"ownerId\":99}"));
        mockWebServer.enqueue(new MockResponse().setResponseCode(200));

        TeamLookupResponse team = playerServiceClient.getTeamById(1L);
        playerServiceClient.updatePlayerStats(new UpdatePlayerStatsRequest(99L, true, 3, 1));

        RecordedRequest lookupRequest = mockWebServer.takeRequest();
        RecordedRequest updateRequest = mockWebServer.takeRequest();

        assertThat(team.getOwnerId()).isEqualTo(99L);
        assertThat(lookupRequest.getMethod()).isEqualTo("GET");
        assertThat(lookupRequest.getPath()).isEqualTo("/api/teams/1");
        assertThat(updateRequest.getMethod()).isEqualTo("POST");
        assertThat(updateRequest.getPath()).isEqualTo("/api/stats/update");
    }
}
