package com.gamehub.tournamentservice.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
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
}
