package com.gamehub.tournamentservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TournamentCreateRequest {

    @NotBlank(message = "Tournament name is required")
    @Size(min = 3, max = 100, message = "Tournament name must be between 3 and 100 characters")
    private String name;

    @NotBlank(message = "Game name is required")
    @Size(min = 2, max = 50, message = "Game name must be between 2 and 50 characters")
    private String gameName;

    @NotNull(message = "Start date is required")
    @Future(message = "Start date must be in the future")
    private LocalDate startDate;

    @NotNull(message = "Max teams is required")
    @Min(value = 2, message = "Tournament must allow at least 2 teams")
    @Max(value = 128, message = "Tournament cannot exceed 128 teams")
    private Integer maxTeams;

    @NotNull(message = "Prize pool is required")
    @DecimalMin(value = "0.01", message = "Prize pool must be greater than 0")
    private BigDecimal prizePool;

    public TournamentCreateRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGameName() {
        return gameName;
    }

    public void setGameName(String gameName) {
        this.gameName = gameName;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public Integer getMaxTeams() {
        return maxTeams;
    }

    public void setMaxTeams(Integer maxTeams) {
        this.maxTeams = maxTeams;
    }

    public BigDecimal getPrizePool() {
        return prizePool;
    }

    public void setPrizePool(BigDecimal prizePool) {
        this.prizePool = prizePool;
    }
}
