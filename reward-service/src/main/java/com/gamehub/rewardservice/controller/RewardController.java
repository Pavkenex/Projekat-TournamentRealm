package com.gamehub.rewardservice.controller;

import com.gamehub.rewardservice.dto.DistributeRewardRequest;
import com.gamehub.rewardservice.dto.InitializeRewardRequest;
import com.gamehub.rewardservice.dto.RewardResponse;
import com.gamehub.rewardservice.service.RewardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardController {

    private final RewardService rewardService;

    @PostMapping
    public ResponseEntity<RewardResponse> initializeReward(@Valid @RequestBody InitializeRewardRequest request) {
        RewardResponse response = rewardService.initializeReward(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/distribute")
    public ResponseEntity<Void> distributeReward(@Valid @RequestBody DistributeRewardRequest request) {
        rewardService.distributeReward(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<RewardResponse> getRewardById(@PathVariable Long id) {
        RewardResponse response = rewardService.getRewardById(id);
        return ResponseEntity.ok(response);
    }
}
