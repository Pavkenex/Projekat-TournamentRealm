package com.gamehub.tournamentservice.controller;

import com.gamehub.tournamentservice.dto.TeamRegistrationRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationResponse;
import com.gamehub.tournamentservice.dto.TournamentCreateRequest;
import com.gamehub.tournamentservice.dto.TournamentResponse;
import com.gamehub.tournamentservice.service.TournamentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController {

    private final TournamentService tournamentService;

    public TournamentController(TournamentService tournamentService) {
        this.tournamentService = tournamentService;
    }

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
}
