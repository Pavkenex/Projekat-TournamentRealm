package com.gamehub.tournamentservice.dto;

import jakarta.validation.constraints.NotNull;

public class TeamRegistrationRequest {

    @NotNull(message = "Team ID is required")
    private Long teamId;

    public TeamRegistrationRequest() {
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }
}
