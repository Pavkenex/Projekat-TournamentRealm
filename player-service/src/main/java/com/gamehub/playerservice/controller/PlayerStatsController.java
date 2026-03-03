package com.gamehub.playerservice.controller;

import com.gamehub.playerservice.dto.PlayerStatsResponse;
import com.gamehub.playerservice.dto.UpdateStatsRequest;
import com.gamehub.playerservice.service.PlayerStatsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stats")
public class PlayerStatsController {

    private final PlayerStatsService playerStatsService;

    public PlayerStatsController(PlayerStatsService playerStatsService) {
        this.playerStatsService = playerStatsService;
    }

    @GetMapping("/player/{playerId}")
    public ResponseEntity<PlayerStatsResponse> getPlayerStats(@PathVariable("playerId") Long playerId) {
        PlayerStatsResponse response = playerStatsService.getStatsByPlayerId(playerId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/update")
    public ResponseEntity<PlayerStatsResponse> updateStats(@Valid @RequestBody UpdateStatsRequest request) {
        PlayerStatsResponse response = playerStatsService.updateStats(request);
        return ResponseEntity.ok(response);
    }
}
