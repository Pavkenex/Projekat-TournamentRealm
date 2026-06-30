package com.gamehub.tournamentservice.controller;

import com.gamehub.tournamentservice.dto.StatusTransitionRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationResponse;
import com.gamehub.tournamentservice.dto.TournamentCreateRequest;
import com.gamehub.tournamentservice.dto.TournamentResponse;
import com.gamehub.tournamentservice.service.TournamentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
public class TournamentController {

    private final TournamentService tournamentService;

    @PostMapping
    public ResponseEntity<TournamentResponse> createTournament(@Valid @RequestBody TournamentCreateRequest request) {
        TournamentResponse response = tournamentService.createTournament(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TournamentResponse> getTournament(@PathVariable("id") Long id) {
        TournamentResponse response = tournamentService.getTournamentById(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/register")
    public ResponseEntity<TeamRegistrationResponse> registerTeam(
            @PathVariable("id") Long id,
            @Valid @RequestBody TeamRegistrationRequest request) {
        TeamRegistrationResponse response = tournamentService.registerTeam(id, request);
        return ResponseEntity.ok(response);
    }
    @PatchMapping("/{id}/approve")
    public ResponseEntity<TeamRegistrationResponse> approveTeam(@PathVariable("id") Long id, @RequestParam("teamId") Long teamId) {
        TeamRegistrationResponse response= tournamentService.approveTeam(id, teamId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TournamentResponse> updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody StatusTransitionRequest request) {
        TournamentResponse response = tournamentService.updateStatus(id, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/winner/player/{playerId}")
    public ResponseEntity<Boolean> isWinnerPlayer(
            @PathVariable("id") Long id,
            @PathVariable("playerId") Long playerId) {
        boolean winner = tournamentService.isWinnerPlayer(id, playerId);
        return ResponseEntity.ok(winner);
    }
}
