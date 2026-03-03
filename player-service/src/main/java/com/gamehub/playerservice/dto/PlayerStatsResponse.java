package com.gamehub.playerservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PlayerStatsResponse {

    private Long id;
    private Long playerId;
    private Integer matchesPlayed;
    private Integer wins;
    private Integer losses;
    private Integer totalKills;
    private Integer totalDeaths;
    private Integer rankPoints;
}
