package com.gamehub.tournamentservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MatchCompletionRequest {

    @NotNull(message = "Score A is required")
    @Min(value = 0, message = "Score A must be non-negative")
    private Integer scoreA;

    @NotNull(message = "Score B is required")
    @Min(value = 0, message = "Score B must be non-negative")
    private Integer scoreB;
}
