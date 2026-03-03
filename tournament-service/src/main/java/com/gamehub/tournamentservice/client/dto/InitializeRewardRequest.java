package com.gamehub.tournamentservice.client.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InitializeRewardRequest {
    private Long tournamentId;
    private BigDecimal totalAmount;
}
