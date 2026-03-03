package com.gamehub.rewardservice.integration;

import com.gamehub.rewardservice.client.TournamentServiceClient;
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
class RewardToTournamentFeignIT {

    private static MockWebServer mockWebServer;

    @Autowired
    private TournamentServiceClient tournamentServiceClient;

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
        registry.add("clients.tournament-service.url", () -> mockWebServer.url("/").toString());
    }

    @Test
    void shouldVerifyWinnerViaTournamentFeignClient() throws Exception {
        mockWebServer.enqueue(new MockResponse()
            .setResponseCode(200)
            .addHeader("Content-Type", "application/json")
            .setBody("true"));

        Boolean winner = tournamentServiceClient.isWinnerPlayer(10L, 99L);
        RecordedRequest request = mockWebServer.takeRequest();

        assertThat(winner).isTrue();
        assertThat(request.getMethod()).isEqualTo("GET");
        assertThat(request.getPath()).isEqualTo("/api/tournaments/10/winner/player/99");
    }
}
