package com.gamehub.playerservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamehub.playerservice.dto.*;
import com.gamehub.playerservice.repository.PlayerRepository;
import com.gamehub.playerservice.repository.PlayerStatsRepository;
import com.gamehub.playerservice.repository.TeamMemberRepository;
import com.gamehub.playerservice.repository.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlayerControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private PlayerStatsRepository playerStatsRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @BeforeEach
    void setUp() {
        teamMemberRepository.deleteAll();
        teamRepository.deleteAll();
        playerStatsRepository.deleteAll();
        playerRepository.deleteAll();
    }

    @Test
    void shouldRegisterPlayerSuccessfully() throws Exception {
        // Given
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("newPlayer");
        request.setEmail("new@example.com");
        request.setPassword("password123");

        // When/Then
        mockMvc.perform(post("/api/players/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.username", is("newPlayer")))
                .andExpect(jsonPath("$.email", is("new@example.com")))
                .andExpect(jsonPath("$.active", is(true)));
    }

    @Test
    void shouldRejectInvalidPlayerRegistration() throws Exception {
        // Given - empty username
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("");
        request.setEmail("invalid@example.com");
        request.setPassword("password");

        // When/Then
        mockMvc.perform(post("/api/players/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", not(emptyString())))
                .andExpect(jsonPath("$.error", not(emptyString())))
                .andExpect(jsonPath("$.errors", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors", notNullValue()));
    }

    @Test
    void shouldGetPlayerById() throws Exception {
        // Given
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("testPlayer");
        request.setEmail("test@example.com");
        request.setPassword("password");

        String response = mockMvc.perform(post("/api/players/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getContentAsString();

        Long playerId = objectMapper.readValue(response, PlayerResponse.class).getId();

        // When/Then
        mockMvc.perform(get("/api/players/{id}", playerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(playerId.intValue())))
                .andExpect(jsonPath("$.username", is("testPlayer")));
    }

    @Test
    void shouldReturnNotFoundForNonexistentPlayer() throws Exception {
        // When/Then
        mockMvc.perform(get("/api/players/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", not(emptyString())))
                .andExpect(jsonPath("$.error", not(emptyString())));
    }

    @Test
    void shouldCreateTeamSuccessfully() throws Exception {
        // Given - create a player first
        PlayerRegistrationRequest playerReq = new PlayerRegistrationRequest();
        playerReq.setUsername("owner");
        playerReq.setEmail("owner@example.com");
        playerReq.setPassword("password");

        String playerResponse = mockMvc.perform(post("/api/players/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(playerReq)))
                .andReturn().getResponse().getContentAsString();

        Long ownerId = objectMapper.readValue(playerResponse, PlayerResponse.class).getId();

        TeamCreateRequest teamReq = new TeamCreateRequest();
        teamReq.setName("EliteTeam");
        teamReq.setOwnerId(ownerId);

        // When/Then
        mockMvc.perform(post("/api/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(teamReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("EliteTeam")))
                .andExpect(jsonPath("$.ownerId", is(ownerId.intValue())));
    }

    @Test
    void shouldGetPlayerStatsSuccessfully() throws Exception {
        // Given
        PlayerRegistrationRequest request = new PlayerRegistrationRequest();
        request.setUsername("statsPlayer");
        request.setEmail("stats@example.com");
        request.setPassword("password");

        String response = mockMvc.perform(post("/api/players/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getContentAsString();

        Long playerId = objectMapper.readValue(response, PlayerResponse.class).getId();

        // When/Then
        mockMvc.perform(get("/api/stats/player/{playerId}", playerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playerId", is(playerId.intValue())))
                .andExpect(jsonPath("$.matchesPlayed", is(0)))
                .andExpect(jsonPath("$.rankPoints", is(1000)));
    }

    @Test
    void shouldUpdateStatsSuccessfully() throws Exception {
        // Given
        PlayerRegistrationRequest playerReq = new PlayerRegistrationRequest();
        playerReq.setUsername("combatPlayer");
        playerReq.setEmail("combat@example.com");
        playerReq.setPassword("password");

        String playerResponse = mockMvc.perform(post("/api/players/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(playerReq)))
                .andReturn().getResponse().getContentAsString();

        Long playerId = objectMapper.readValue(playerResponse, PlayerResponse.class).getId();

        UpdateStatsRequest statsReq = new UpdateStatsRequest();
        statsReq.setPlayerId(playerId);
        statsReq.setWon(true);
        statsReq.setKills(15);
        statsReq.setDeaths(5);

        // When/Then
        mockMvc.perform(post("/api/stats/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statsReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchesPlayed", is(1)))
                .andExpect(jsonPath("$.wins", is(1)))
                .andExpect(jsonPath("$.totalKills", is(15)))
                .andExpect(jsonPath("$.totalDeaths", is(5)))
                .andExpect(jsonPath("$.rankPoints", is(1035))); // 1000 + 25 (win) + 15 - 5
    }
}
