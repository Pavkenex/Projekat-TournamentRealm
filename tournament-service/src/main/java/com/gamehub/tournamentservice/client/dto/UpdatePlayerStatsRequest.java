package com.gamehub.tournamentservice.client.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePlayerStatsRequest {
    private Long playerId;
    private Boolean won;
    private Integer kills;
    private Integer deaths;
}
