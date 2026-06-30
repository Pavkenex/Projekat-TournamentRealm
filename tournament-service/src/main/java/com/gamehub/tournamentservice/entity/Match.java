package com.gamehub.tournamentservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "`match`")
@Getter
@Setter
@NoArgsConstructor
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false, name = "tournament_id")
    private Long tournamentId;

    @NotNull
    @Min(1)
    @Column(nullable = false, name = "round_number")
    private Integer roundNumber;

    @Column(name = "team_a_id")
    private Long teamAId;

    @Column(name = "team_b_id")
    private Long teamBId;

    @Column(name = "score_a")
    private Integer scoreA;

    @Column(name = "score_b")
    private Integer scoreB;

    @Column(name = "winner_team_id")
    private Long winnerTeamId;

    @NotNull
    @Column(nullable = false, length = 20)
    private String status;
}
