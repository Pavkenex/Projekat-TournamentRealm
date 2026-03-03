package com.gamehub.tournamentservice.dto;

import lombok.Data;

@Data
public class MatchResponse {
    private Long id;
    private Long tournamentId;
    private Integer roundNumber;
    private Long teamAId;
    private Long teamBId;
    private Integer scoreA;
    private Integer scoreB;
    private Long winnerTeamId;
    private String status;
}
