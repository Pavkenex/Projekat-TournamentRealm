package com.gamehub.tournamentservice.dto;

import lombok.Data;

@Data
public class BracketGenerationResponse {
    private Long tournamentId;
    private Integer totalRounds;
    private Integer totalMatches;
    private String message;
}
