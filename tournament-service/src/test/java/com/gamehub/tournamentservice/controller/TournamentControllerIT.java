package com.gamehub.tournamentservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamehub.tournamentservice.dto.TeamRegistrationRequest;
import com.gamehub.tournamentservice.dto.TournamentCreateRequest;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class TournamentControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCreateTournamentSuccessfully() throws Exception {
        // Given
        TournamentCreateRequest request = new TournamentCreateRequest();
        request.setName("Spring Championship 2026");
        request.setGameName("League of Legends");
        request.setStartDate(LocalDate.now().plusDays(7));
        request.setMaxTeams(16);
        request.setPrizePool(new BigDecimal("10000.00"));

        // When & Then
        mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Spring Championship 2026"))
                .andExpect(jsonPath("$.gameName").value("League of Legends"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.maxTeams").value(16))
                .andExpect(jsonPath("$.prizePool").value(10000.00));
    }

    @Test
    void shouldRejectInvalidTournamentCreation() throws Exception {
        // Given - missing required fields
        TournamentCreateRequest request = new TournamentCreateRequest();
        request.setName(""); // Invalid: empty name

        // When & Then
        mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRegisterTeamToTournament() throws Exception {
        // Given - First create a tournament
        TournamentCreateRequest createRequest = new TournamentCreateRequest();
        createRequest.setName("Test Tournament");
        createRequest.setGameName("Dota 2");
        createRequest.setStartDate(LocalDate.now().plusDays(10));
        createRequest.setMaxTeams(8);
        createRequest.setPrizePool(new BigDecimal("5000.00"));

        String createResponse = mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long tournamentId = objectMapper.readTree(createResponse).get("id").asLong();

        TeamRegistrationRequest registrationRequest = new TeamRegistrationRequest();
        registrationRequest.setTeamId(100L);

        // When & Then
        mockMvc.perform(post("/api/tournaments/{id}/register", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registrationRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tournamentId").value(tournamentId))
                .andExpect(jsonPath("$.teamId").value(100L))
                .andExpect(jsonPath("$.approved").value(false));
    }

    @Test
    void shouldRejectRegistrationWhenTournamentFull() throws Exception {
        // Given - Create tournament with max 2 teams
        TournamentCreateRequest createRequest = new TournamentCreateRequest();
        createRequest.setName("Small Tournament");
        createRequest.setGameName("CS:GO");
        createRequest.setStartDate(LocalDate.now().plusDays(5));
        createRequest.setMaxTeams(2);
        createRequest.setPrizePool(new BigDecimal("1000.00"));

        String createResponse = mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long tournamentId = objectMapper.readTree(createResponse).get("id").asLong();

        // Register first team
        TeamRegistrationRequest team1 = new TeamRegistrationRequest();
        team1.setTeamId(101L);
        mockMvc.perform(post("/api/tournaments/{id}/register", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(team1)))
                .andExpect(status().isOk());

        // Register second team
        TeamRegistrationRequest team2 = new TeamRegistrationRequest();
        team2.setTeamId(102L);
        mockMvc.perform(post("/api/tournaments/{id}/register", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(team2)))
                .andExpect(status().isOk());

        // Try to register third team - should fail
        TeamRegistrationRequest team3 = new TeamRegistrationRequest();
        team3.setTeamId(103L);
        mockMvc.perform(post("/api/tournaments/{id}/register", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(team3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Tournament is full. Maximum teams: 2"));
    }

    @Test
    void shouldGetTournamentById() throws Exception {
        // Given
        TournamentCreateRequest createRequest = new TournamentCreateRequest();
        createRequest.setName("Retrieve Test Tournament");
        createRequest.setGameName("Valorant");
        createRequest.setStartDate(LocalDate.now().plusDays(14));
        createRequest.setMaxTeams(32);
        createRequest.setPrizePool(new BigDecimal("25000.00"));

        String createResponse = mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long tournamentId = objectMapper.readTree(createResponse).get("id").asLong();

        // When & Then
        mockMvc.perform(get("/api/tournaments/{id}", tournamentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tournamentId))
                .andExpect(jsonPath("$.name").value("Retrieve Test Tournament"))
                .andExpect(jsonPath("$.gameName").value("Valorant"));
    }

    @Test
    void shouldReturn404WhenTournamentNotFound() throws Exception {
        mockMvc.perform(get("/api/tournaments/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Tournament not found with id: 999999"));
    }

    @Test
    void shouldTransitionTournamentStatusFromOpenToInProgress() throws Exception {
        // Given - Create a tournament
        TournamentCreateRequest createRequest = new TournamentCreateRequest();
        createRequest.setName("Status Test Tournament");
        createRequest.setGameName("Overwatch");
        createRequest.setStartDate(LocalDate.now().plusDays(3));
        createRequest.setMaxTeams(8);
        createRequest.setPrizePool(new BigDecimal("3000.00"));

        String createResponse = mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long tournamentId = objectMapper.readTree(createResponse).get("id").asLong();

        // When & Then - Transition to IN_PROGRESS
        String statusRequest = "{\"status\":\"IN_PROGRESS\"}";
        mockMvc.perform(patch("/api/tournaments/{id}/status", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tournamentId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void shouldTransitionTournamentStatusFromInProgressToFinished() throws Exception {
        // Given - Create a tournament
        TournamentCreateRequest createRequest = new TournamentCreateRequest();
        createRequest.setName("Finish Test Tournament");
        createRequest.setGameName("Fortnite");
        createRequest.setStartDate(LocalDate.now().plusDays(2));
        createRequest.setMaxTeams(16);
        createRequest.setPrizePool(new BigDecimal("7500.00"));

        String createResponse = mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long tournamentId = objectMapper.readTree(createResponse).get("id").asLong();

        // First transition to IN_PROGRESS
        String toInProgressRequest = "{\"status\":\"IN_PROGRESS\"}";
        mockMvc.perform(patch("/api/tournaments/{id}/status", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toInProgressRequest))
                .andExpect(status().isOk());

        // When & Then - Transition to FINISHED
        String toFinishedRequest = "{\"status\":\"FINISHED\"}";
        mockMvc.perform(patch("/api/tournaments/{id}/status", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toFinishedRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tournamentId))
                .andExpect(jsonPath("$.status").value("FINISHED"));
    }

    @Test
    void shouldRejectInvalidStatusTransitionFromOpenToFinished() throws Exception {
        // Given - Create a tournament
        TournamentCreateRequest createRequest = new TournamentCreateRequest();
        createRequest.setName("Invalid Transition Tournament");
        createRequest.setGameName("Apex Legends");
        createRequest.setStartDate(LocalDate.now().plusDays(5));
        createRequest.setMaxTeams(12);
        createRequest.setPrizePool(new BigDecimal("4000.00"));

        String createResponse = mockMvc.perform(post("/api/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long tournamentId = objectMapper.readTree(createResponse).get("id").asLong();

        // When & Then - Try invalid transition to FINISHED
        String statusRequest = "{\"status\":\"FINISHED\"}";
        mockMvc.perform(patch("/api/tournaments/{id}/status", tournamentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid status transition from OPEN to FINISHED"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldRejectStatusTransitionForNonExistentTournament() throws Exception {
        String statusRequest = "{\"status\":\"IN_PROGRESS\"}";
        mockMvc.perform(patch("/api/tournaments/999999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusRequest))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Tournament not found with id: 999999"));
    }
}
