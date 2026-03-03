package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.*;
import com.gamehub.playerservice.entity.Team;
import com.gamehub.playerservice.entity.TeamMember;
import com.gamehub.playerservice.repository.TeamMemberRepository;
import com.gamehub.playerservice.repository.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TeamMembershipServiceTest {

    @Autowired
    private TeamService teamService;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    private Long playerId1;
    private Long playerId2;

    @BeforeEach
    void setUp() {
        teamMemberRepository.deleteAll();
        teamRepository.deleteAll();

        // Create test players
        PlayerRegistrationRequest req1 = new PlayerRegistrationRequest();
        req1.setUsername("player1");
        req1.setEmail("player1@example.com");
        req1.setPassword("password");
        playerId1 = playerService.registerPlayer(req1).getId();

        PlayerRegistrationRequest req2 = new PlayerRegistrationRequest();
        req2.setUsername("player2");
        req2.setEmail("player2@example.com");
        req2.setPassword("password");
        playerId2 = playerService.registerPlayer(req2).getId();
    }

    @Test
    void shouldCreateTeamSuccessfully() {
        // Given
        TeamCreateRequest request = new TeamCreateRequest();
        request.setName("TeamAlpha");
        request.setOwnerId(playerId1);

        // When
        TeamResponse response = teamService.createTeam(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("TeamAlpha");
        assertThat(response.getOwnerId()).isEqualTo(playerId1);

        // Verify team exists
        Team savedTeam = teamRepository.findById(response.getId()).orElse(null);
        assertThat(savedTeam).isNotNull();
    }

    @Test
    void shouldJoinTeamSuccessfully() {
        // Given
        TeamCreateRequest createRequest = new TeamCreateRequest();
        createRequest.setName("TeamBeta");
        createRequest.setOwnerId(playerId1);
        TeamResponse team = teamService.createTeam(createRequest);

        JoinTeamRequest joinRequest = new JoinTeamRequest();
        joinRequest.setTeamId(team.getId());
        joinRequest.setPlayerId(playerId2);

        // When
        TeamMemberResponse response = teamService.joinTeam(joinRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getTeamId()).isEqualTo(team.getId());
        assertThat(response.getPlayerId()).isEqualTo(playerId2);

        // Verify membership
        TeamMember member = teamMemberRepository.findByTeamIdAndPlayerId(team.getId(), playerId2).orElse(null);
        assertThat(member).isNotNull();
    }

    @Test
    void shouldRejectJoinTeamWhenPlayerAlreadyInAnotherTeam() {
        // Given
        TeamCreateRequest createRequest1 = new TeamCreateRequest();
        createRequest1.setName("TeamGamma");
        createRequest1.setOwnerId(playerId1);
        TeamResponse team1 = teamService.createTeam(createRequest1);

        JoinTeamRequest joinRequest1 = new JoinTeamRequest();
        joinRequest1.setTeamId(team1.getId());
        joinRequest1.setPlayerId(playerId2);
        teamService.joinTeam(joinRequest1);

        TeamCreateRequest createRequest2 = new TeamCreateRequest();
        createRequest2.setName("TeamDelta");
        createRequest2.setOwnerId(playerId1);
        TeamResponse team2 = teamService.createTeam(createRequest2);

        JoinTeamRequest joinRequest2 = new JoinTeamRequest();
        joinRequest2.setTeamId(team2.getId());
        joinRequest2.setPlayerId(playerId2);

        // When/Then
        assertThatThrownBy(() -> teamService.joinTeam(joinRequest2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Player is already in a team");
    }
}
