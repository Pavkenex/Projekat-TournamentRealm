package com.gamehub.apigateway.security;

import com.gamehub.apigateway.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class JwtFilterTest {

    private static final String SECRET = "test-jwt-secret-key-for-gamehub-gateway-hs256-32chars-minimum";

    @Test
    void shouldValidateTokenAndExtractClaims() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60000);

        String token = jwtUtil.generateToken("alice", "ADMIN");

        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void shouldRejectInvalidTokenAndReturnUnauthorized() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60000);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, new GlobalExceptionHandler());

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/tournaments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean chainInvoked = new AtomicBoolean(false);
        WebFilterChain chain = e -> {
            chainInvoked.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertThat(chainInvoked.get()).isFalse();
        assertThat(exchange.getResponse().getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void shouldContinueChainWhenTokenIsMissing() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60000);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, new GlobalExceptionHandler());

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/tournaments").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean chainInvoked = new AtomicBoolean(false);
        WebFilterChain chain = e -> {
            chainInvoked.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertThat(chainInvoked.get()).isTrue();
    }
}
