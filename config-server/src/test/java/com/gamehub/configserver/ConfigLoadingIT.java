package com.gamehub.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "CONFIG_REPO_LOCATIONS=file:./config-repo,file:../config-repo"
        }
)
class ConfigLoadingIT {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldLoadPlayerServiceConfigurationFromConfigRepo() {
        ResponseEntity<String> response = restTemplate.getForEntity("/player-service/default", String.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).contains("\"name\":\"player-service\"");
        assertThat(response.getBody()).contains("player_db");
    }
}
