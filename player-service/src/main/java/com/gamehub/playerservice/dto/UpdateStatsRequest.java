package com.gamehub.playerservice.dto;

import jakarta.validation.constraints.NotNull;

public class UpdateStatsRequest {

    @NotNull(message = "Player ID is required")
    private Long playerId;

    @NotNull(message = "Won status is required")
    private Boolean won;

    @NotNull(message = "Kills count is required")
    private Integer kills;

    @NotNull(message = "Deaths count is required")
    private Integer deaths;

    // Getters and Setters
    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public Boolean getWon() {
        return won;
    }

    public void setWon(Boolean won) {
        this.won = won;
    }

    public Integer getKills() {
        return kills;
    }

    public void setKills(Integer kills) {
        this.kills = kills;
    }

    public Integer getDeaths() {
        return deaths;
    }

    public void setDeaths(Integer deaths) {
        this.deaths = deaths;
    }
}
