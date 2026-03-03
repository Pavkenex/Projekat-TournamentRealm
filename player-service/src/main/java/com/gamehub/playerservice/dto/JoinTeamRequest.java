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
public class JoinTeamRequest {

    @NotNull(message = "Team ID is required")
    private Long teamId;

    @NotNull(message = "Player ID is required")
    private Long playerId;
}
