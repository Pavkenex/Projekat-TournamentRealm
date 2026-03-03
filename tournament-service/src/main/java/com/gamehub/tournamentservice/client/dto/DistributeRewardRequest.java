package com.gamehub.tournamentservice.client.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DistributeRewardRequest {
    private Long rewardId;
    private Long winnerId;
}
