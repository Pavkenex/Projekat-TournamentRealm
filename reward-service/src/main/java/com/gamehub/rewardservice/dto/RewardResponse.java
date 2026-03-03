package com.gamehub.rewardservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RewardResponse {
    private Long id;
    private Long tournamentId;
    private BigDecimal totalAmount;
    private boolean distributed;
}
