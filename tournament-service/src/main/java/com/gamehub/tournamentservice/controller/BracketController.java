package com.gamehub.tournamentservice.controller;

import com.gamehub.tournamentservice.dto.BracketGenerationResponse;
import com.gamehub.tournamentservice.dto.MatchCompletionRequest;
import com.gamehub.tournamentservice.dto.MatchResponse;
import com.gamehub.tournamentservice.service.BracketService;
import com.gamehub.tournamentservice.service.MatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
@Slf4j
public class BracketController {

    private final BracketService bracketService;
    private final MatchService matchService;

    @PostMapping("/{tournamentId}/bracket/generate")
    public ResponseEntity<BracketGenerationResponse> generateBracket(@PathVariable("tournamentId") Long tournamentId) {
        log.info("Received request to generate bracket for tournament {}", tournamentId);
        BracketGenerationResponse response = bracketService.generateBracket(tournamentId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/matches/{matchId}")
    public ResponseEntity<MatchResponse> getMatch(@PathVariable("matchId") Long matchId) {
        log.info("Received request to get match {}", matchId);
        MatchResponse response = matchService.getMatchById(matchId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/matches/{matchId}/complete")
    public ResponseEntity<MatchResponse> completeMatch(
            @PathVariable("matchId") Long matchId,
            @Valid @RequestBody MatchCompletionRequest request) {
        log.info("Received request to complete match {} with scores A:{} B:{}", 
                matchId, request.getScoreA(), request.getScoreB());
        MatchResponse response = matchService.completeMatch(matchId, request);
        return ResponseEntity.ok(response);
    }
}
