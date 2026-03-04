package com.gamehub.apigateway.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(GatewayAuthorizationTest.TestEndpoints.class)
class GatewayAuthorizationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void shouldRejectTournamentCreateWithoutToken() {
        webTestClient.post()
                .uri("/api/tournaments")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void shouldRejectTournamentCreateForPlayerRole() {
        String playerToken = jwtUtil.generateToken("player1", "PLAYER");

        webTestClient.post()
                .uri("/api/tournaments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + playerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void shouldAllowTournamentCreateForAdminRole() {
        String adminToken = jwtUtil.generateToken("admin1", "ADMIN");

        webTestClient.post()
                .uri("/api/tournaments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldAllowPlayerFlowsForPlayerRole() {
        String playerToken = jwtUtil.generateToken("player1", "PLAYER");

        webTestClient.get()
                .uri("/api/tournaments/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + playerToken)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldRejectBracketGenerationForPlayerRole() {
        String playerToken = jwtUtil.generateToken("player1", "PLAYER");

        webTestClient.post()
                .uri("/api/tournaments/1/bracket/generate")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + playerToken)
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void shouldAllowBracketGenerationForAdminRole() {
        String adminToken = jwtUtil.generateToken("admin1", "ADMIN");

        webTestClient.post()
                .uri("/api/tournaments/1/bracket/generate")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange()
                .expectStatus().isOk();
    }

    @RestController
    static class TestEndpoints {

        @PostMapping("/api/tournaments")
        public String createTournament() {
            return "ok";
        }

        @GetMapping("/api/tournaments/1")
        public String getTournament() {
            return "ok";
        }

        @PostMapping("/api/tournaments/1/bracket/generate")
        public String generateBracket() {
            return "ok";
        }
    }
}
