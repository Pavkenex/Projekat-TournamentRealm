package com.gamehub.rewardservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DistributeRewardRequest {
    
    @NotNull(message = "Reward ID is required")
    private Long rewardId;
    
    @NotNull(message = "Winner ID is required")
    private Long winnerId;
}
