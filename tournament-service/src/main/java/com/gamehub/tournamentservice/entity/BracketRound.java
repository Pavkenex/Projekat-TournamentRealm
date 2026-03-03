package com.gamehub.tournamentservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "bracket_round")
@Getter
@Setter
@NoArgsConstructor
public class BracketRound {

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

    @Column(nullable = false, name = "created_at")
    private LocalDateTime createdAt;
}
