package com.gamehub.tournamentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TeamRegistrationResponse {

    private Long id;
    private Long tournamentId;
    private Long teamId;
    private boolean approved;
}
