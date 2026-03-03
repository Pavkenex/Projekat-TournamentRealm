package com.gamehub.playerservice.service;

import com.gamehub.playerservice.dto.JoinTeamRequest;
import com.gamehub.playerservice.dto.TeamCreateRequest;
import com.gamehub.playerservice.dto.TeamMemberResponse;
import com.gamehub.playerservice.dto.TeamResponse;
import com.gamehub.playerservice.entity.Team;
import com.gamehub.playerservice.entity.TeamMember;
import com.gamehub.playerservice.exception.PlayerNotFoundException;
import com.gamehub.playerservice.repository.PlayerRepository;
import com.gamehub.playerservice.repository.TeamMemberRepository;
import com.gamehub.playerservice.repository.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final PlayerRepository playerRepository;

    public TeamService(TeamRepository teamRepository, 
                      TeamMemberRepository teamMemberRepository,
                      PlayerRepository playerRepository) {
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.playerRepository = playerRepository;
    }

    @Transactional
    public TeamResponse createTeam(TeamCreateRequest request) {
        // Verify owner exists
        if (!playerRepository.existsById(request.getOwnerId())) {
            throw new PlayerNotFoundException(request.getOwnerId());
        }

        // Create team
        Team team = new Team();
        team.setName(request.getName());
        team.setOwnerId(request.getOwnerId());

        Team savedTeam = teamRepository.save(team);

        return mapToResponse(savedTeam);
    }

    @Transactional
    public TeamMemberResponse joinTeam(JoinTeamRequest request) {
        // Verify player exists
        if (!playerRepository.existsById(request.getPlayerId())) {
            throw new PlayerNotFoundException(request.getPlayerId());
        }

        // Verify team exists
        if (!teamRepository.existsById(request.getTeamId())) {
            throw new IllegalStateException("Team not found with id: " + request.getTeamId());
        }

        // Check if player is already in a team
        if (teamMemberRepository.existsByPlayerId(request.getPlayerId())) {
            throw new IllegalStateException("Player is already in a team");
        }

        // Create team member
        TeamMember member = new TeamMember();
        member.setTeamId(request.getTeamId());
        member.setPlayerId(request.getPlayerId());

        TeamMember savedMember = teamMemberRepository.save(member);

        return mapToMemberResponse(savedMember);
    }

    public TeamResponse getTeamById(Long id) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Team not found with id: " + id));
        return mapToResponse(team);
    }

    private TeamResponse mapToResponse(Team team) {
        TeamResponse response = new TeamResponse();
        response.setId(team.getId());
        response.setName(team.getName());
        response.setOwnerId(team.getOwnerId());
        response.setCreatedAt(team.getCreatedAt());
        return response;
    }

    private TeamMemberResponse mapToMemberResponse(TeamMember member) {
        TeamMemberResponse response = new TeamMemberResponse();
        response.setId(member.getId());
        response.setTeamId(member.getTeamId());
        response.setPlayerId(member.getPlayerId());
        response.setJoinedAt(member.getJoinedAt());
        return response;
    }
}
