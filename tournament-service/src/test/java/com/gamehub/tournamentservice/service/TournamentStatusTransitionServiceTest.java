package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.dto.StatusTransitionRequest;
import com.gamehub.tournamentservice.dto.TournamentResponse;
import com.gamehub.tournamentservice.entity.Tournament;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import com.gamehub.tournamentservice.exception.InvalidStatusTransitionException;
import com.gamehub.tournamentservice.exception.TournamentNotFoundException;
import com.gamehub.tournamentservice.repository.TournamentRepository;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TournamentStatusTransitionServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentLifecycleService tournamentLifecycleService;

    @InjectMocks
    private TournamentService tournamentService;

    private Tournament tournament;

    @BeforeEach
    void setUp() {
        tournament = new Tournament();
        tournament.setId(1L);
        tournament.setName("Test Tournament");
        tournament.setGameName("Test Game");
        tournament.setStartDate(LocalDate.now().plusDays(7));
        tournament.setStatus(TournamentStatus.OPEN);
        tournament.setMaxTeams(16);
        tournament.setPrizePool(new BigDecimal("5000.00"));
    }

    @Test
    void shouldTransitionFromOpenToInProgress() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.IN_PROGRESS);
        tournament.setStatus(TournamentStatus.OPEN);
        Tournament updatedTournament = new Tournament();
        updatedTournament.setId(1L);
        updatedTournament.setName(tournament.getName());
        updatedTournament.setGameName(tournament.getGameName());
        updatedTournament.setStartDate(tournament.getStartDate());
        updatedTournament.setStatus(TournamentStatus.IN_PROGRESS);
        updatedTournament.setMaxTeams(tournament.getMaxTeams());
        updatedTournament.setPrizePool(tournament.getPrizePool());

        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(updatedTournament);

        // When
        TournamentResponse response = tournamentService.updateStatus(1L, request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(TournamentStatus.IN_PROGRESS);
        verify(tournamentRepository, times(1)).save(any(Tournament.class));
    }

    @Test
    void shouldTransitionFromInProgressToFinished() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.FINISHED);
        tournament.setStatus(TournamentStatus.IN_PROGRESS);
        Tournament updatedTournament = new Tournament();
        updatedTournament.setId(1L);
        updatedTournament.setName(tournament.getName());
        updatedTournament.setGameName(tournament.getGameName());
        updatedTournament.setStartDate(tournament.getStartDate());
        updatedTournament.setStatus(TournamentStatus.FINISHED);
        updatedTournament.setMaxTeams(tournament.getMaxTeams());
        updatedTournament.setPrizePool(tournament.getPrizePool());

        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(updatedTournament);

        // When
        TournamentResponse response = tournamentService.updateStatus(1L, request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(TournamentStatus.FINISHED);
        verify(tournamentRepository, times(1)).save(any(Tournament.class));
    }

    @Test
    void shouldRejectTransitionFromOpenToFinished() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.FINISHED);
        tournament.setStatus(TournamentStatus.OPEN);

        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        // When & Then
        assertThatThrownBy(() -> tournamentService.updateStatus(1L, request))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("Invalid status transition from OPEN to FINISHED");

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void shouldRejectTransitionFromInProgressToOpen() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.OPEN);
        tournament.setStatus(TournamentStatus.IN_PROGRESS);

        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        // When & Then
        assertThatThrownBy(() -> tournamentService.updateStatus(1L, request))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("Invalid status transition from IN_PROGRESS to OPEN");

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void shouldRejectTransitionFromFinishedToAnyStatus() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.IN_PROGRESS);
        tournament.setStatus(TournamentStatus.FINISHED);

        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        // When & Then
        assertThatThrownBy(() -> tournamentService.updateStatus(1L, request))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("Invalid status transition from FINISHED to IN_PROGRESS");

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void shouldAllowKeepingSameStatus() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.OPEN);
        tournament.setStatus(TournamentStatus.OPEN);

        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        // When
        TournamentResponse response = tournamentService.updateStatus(1L, request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(TournamentStatus.OPEN);
        verify(tournamentRepository, times(1)).save(any(Tournament.class));
    }

    @Test
    void shouldThrowNotFoundExceptionWhenTournamentDoesNotExist() {
        // Given
        StatusTransitionRequest request = new StatusTransitionRequest(TournamentStatus.IN_PROGRESS);

        when(tournamentRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> tournamentService.updateStatus(999L, request))
                .isInstanceOf(TournamentNotFoundException.class)
                .hasMessageContaining("Tournament not found with id: 999");

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }
}
