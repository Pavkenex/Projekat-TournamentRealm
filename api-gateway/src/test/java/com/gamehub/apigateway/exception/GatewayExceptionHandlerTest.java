package com.gamehub.apigateway.exception;

import com.gamehub.apigateway.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(GatewayExceptionHandlerTest.TestEndpoints.class)
class GatewayExceptionHandlerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void shouldReturnStandardUnauthorizedPayload() {
        webTestClient.post()
                .uri("/api/tournaments")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized")
                .jsonPath("$.message").exists()
                .jsonPath("$.path").isEqualTo("/api/tournaments")
                .jsonPath("$.timestamp").exists();
    }

    @Test
    void shouldReturnStandardForbiddenPayload() {
        String playerToken = jwtUtil.generateToken("player1", "PLAYER");

        webTestClient.post()
                .uri("/api/tournaments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + playerToken)
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Forbidden")
                .jsonPath("$.message").exists()
                .jsonPath("$.path").isEqualTo("/api/tournaments")
                .jsonPath("$.timestamp").exists();
    }

    @RestController
    static class TestEndpoints {

        @PostMapping("/api/tournaments")
        public String createTournament() {
            return "ok";
        }
    }
}
