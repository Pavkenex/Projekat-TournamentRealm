package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.dto.TeamRegistrationRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationResponse;
import com.gamehub.tournamentservice.entity.Tournament;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import com.gamehub.tournamentservice.entity.TournamentTeam;
import com.gamehub.tournamentservice.exception.TournamentFullException;
import com.gamehub.tournamentservice.exception.TournamentNotFoundException;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import com.gamehub.tournamentservice.repository.TournamentTeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TournamentRegistrationServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentTeamRepository tournamentTeamRepository;

    @Mock
    private TournamentLifecycleService tournamentLifecycleService;

    @InjectMocks
    private TournamentService tournamentService;

    private Tournament tournament;
    private TeamRegistrationRequest registrationRequest;

    @BeforeEach
    void setUp() {
        tournament = new Tournament();
        tournament.setId(1L);
        tournament.setName("Spring Championship 2026");
        tournament.setGameName("League of Legends");
        tournament.setStartDate(LocalDate.now().plusDays(7));
        tournament.setStatus(TournamentStatus.OPEN);
        tournament.setMaxTeams(16);
        tournament.setPrizePool(new BigDecimal("10000.00"));

        registrationRequest = new TeamRegistrationRequest();
        registrationRequest.setTeamId(100L);
    }

    @Test
    void shouldRegisterTeamSuccessfully() {
        // Given
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(tournamentTeamRepository.countByTournamentId(1L)).thenReturn(5L);
        
        TournamentTeam savedTeam = new TournamentTeam();
        savedTeam.setId(1L);
        savedTeam.setTournament(tournament);
        savedTeam.setTeamId(100L);
        savedTeam.setApproved(false);
        
        when(tournamentTeamRepository.save(any(TournamentTeam.class))).thenReturn(savedTeam);

        // When
        TeamRegistrationResponse response = tournamentService.registerTeam(1L, registrationRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getTournamentId()).isEqualTo(1L);
        assertThat(response.getTeamId()).isEqualTo(100L);
        assertThat(response.isApproved()).isFalse();

        verify(tournamentTeamRepository, times(1)).save(any(TournamentTeam.class));
    }

    @Test
    void shouldThrowExceptionWhenTournamentNotFound() {
        // Given
        when(tournamentRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> tournamentService.registerTeam(999L, registrationRequest))
                .isInstanceOf(TournamentNotFoundException.class)
                .hasMessageContaining("Tournament not found with id: 999");
    }

    @Test
    void shouldThrowExceptionWhenTournamentIsFull() {
        // Given
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(tournamentTeamRepository.countByTournamentId(1L)).thenReturn(16L); // maxTeams = 16

        // When & Then
        assertThatThrownBy(() -> tournamentService.registerTeam(1L, registrationRequest))
                .isInstanceOf(TournamentFullException.class)
                .hasMessageContaining("Tournament is full");
    }

    @Test
    void shouldAllowRegistrationWhenBelowMaxTeams() {
        // Given
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(tournamentTeamRepository.countByTournamentId(1L)).thenReturn(15L); // One spot left
        
        TournamentTeam savedTeam = new TournamentTeam();
        savedTeam.setId(1L);
        savedTeam.setTournament(tournament);
        savedTeam.setTeamId(100L);
        savedTeam.setApproved(false);
        
        when(tournamentTeamRepository.save(any(TournamentTeam.class))).thenReturn(savedTeam);

        // When
        TeamRegistrationResponse response = tournamentService.registerTeam(1L, registrationRequest);

        // Then
        assertThat(response).isNotNull();
        verify(tournamentTeamRepository, times(1)).save(any(TournamentTeam.class));
    }
}
