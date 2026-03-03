package com.gamehub.tournamentservice.integration;

import com.gamehub.tournamentservice.client.RewardServiceClient;
import com.gamehub.tournamentservice.client.dto.DistributeRewardRequest;
import com.gamehub.tournamentservice.client.dto.InitializeRewardRequest;
import com.gamehub.tournamentservice.client.dto.RewardResponse;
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

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class TournamentToRewardFeignIT {

    private static MockWebServer mockWebServer;

    @Autowired
    private RewardServiceClient rewardServiceClient;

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
        registry.add("clients.reward-service.url", () -> mockWebServer.url("/").toString());
    }

    @Test
    void shouldInitializeAndDistributeRewardViaFeign() throws Exception {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(201)
            .addHeader("Content-Type", "application/json")
                .setBody("{\"id\":42}"));
        mockWebServer.enqueue(new MockResponse().setResponseCode(200));

        RewardResponse rewardResponse = rewardServiceClient.initializeReward(
                new InitializeRewardRequest(1L, new BigDecimal("1000.00"))
        );

        rewardServiceClient.distributeReward(new DistributeRewardRequest(rewardResponse.getId(), 99L));

        RecordedRequest initRequest = mockWebServer.takeRequest();
        RecordedRequest distributeRequest = mockWebServer.takeRequest();

        assertThat(rewardResponse.getId()).isEqualTo(42L);
        assertThat(initRequest.getMethod()).isEqualTo("POST");
        assertThat(initRequest.getPath()).isEqualTo("/api/rewards");
        assertThat(distributeRequest.getMethod()).isEqualTo("POST");
        assertThat(distributeRequest.getPath()).isEqualTo("/api/rewards/distribute");
    }
}
