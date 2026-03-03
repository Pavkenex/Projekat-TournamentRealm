package com.gamehub.playerservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStatsRequest {

    @NotNull(message = "Player ID is required")
    private Long playerId;

    @NotNull(message = "Won status is required")
    private Boolean won;

    @NotNull(message = "Kills count is required")
    private Integer kills;

    @NotNull(message = "Deaths count is required")
    private Integer deaths;
}
