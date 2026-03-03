package com.gamehub.playerservice.controller;

import com.gamehub.playerservice.dto.PlayerRegistrationRequest;
import com.gamehub.playerservice.dto.PlayerResponse;
import com.gamehub.playerservice.service.PlayerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @PostMapping("/register")
    public ResponseEntity<PlayerResponse> registerPlayer(@Valid @RequestBody PlayerRegistrationRequest request) {
        PlayerResponse response = playerService.registerPlayer(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlayerResponse> getPlayerById(@PathVariable("id") Long id) {
        PlayerResponse response = playerService.getPlayerById(id);
        return ResponseEntity.ok(response);
    }
}
