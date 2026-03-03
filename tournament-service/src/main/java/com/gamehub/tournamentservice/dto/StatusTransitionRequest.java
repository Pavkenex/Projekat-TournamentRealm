package com.gamehub.tournamentservice.dto;

import com.gamehub.tournamentservice.entity.TournamentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatusTransitionRequest {

    @NotNull(message = "Status is required")
    private TournamentStatus status;
}
