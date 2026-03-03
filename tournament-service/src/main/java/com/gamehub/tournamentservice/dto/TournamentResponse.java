package com.gamehub.tournamentservice.dto;

import com.gamehub.tournamentservice.entity.TournamentStatus;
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
public class TournamentResponse {

    private Long id;
    private String name;
    private String gameName;
    private LocalDate startDate;
    private TournamentStatus status;
    private Integer maxTeams;
    private BigDecimal prizePool;
}
