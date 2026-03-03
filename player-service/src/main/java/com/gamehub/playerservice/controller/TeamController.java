package com.gamehub.playerservice.controller;

import com.gamehub.playerservice.dto.JoinTeamRequest;
import com.gamehub.playerservice.dto.TeamCreateRequest;
import com.gamehub.playerservice.dto.TeamMemberResponse;
import com.gamehub.playerservice.dto.TeamResponse;
import com.gamehub.playerservice.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    public ResponseEntity<TeamResponse> createTeam(@Valid @RequestBody TeamCreateRequest request) {
        TeamResponse response = teamService.createTeam(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/join")
    public ResponseEntity<TeamMemberResponse> joinTeam(@Valid @RequestBody JoinTeamRequest request) {
        TeamMemberResponse response = teamService.joinTeam(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamResponse> getTeamById(@PathVariable("id") Long id) {
        TeamResponse response = teamService.getTeamById(id);
        return ResponseEntity.ok(response);
    }
}
