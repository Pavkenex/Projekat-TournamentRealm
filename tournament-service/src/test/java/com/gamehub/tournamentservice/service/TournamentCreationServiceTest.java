package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.dto.TournamentCreateRequest;
import com.gamehub.tournamentservice.dto.TournamentResponse;
import com.gamehub.tournamentservice.entity.Tournament;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TournamentCreationServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentLifecycleService tournamentLifecycleService;

    @InjectMocks
    private TournamentService tournamentService;

    private TournamentCreateRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new TournamentCreateRequest();
        validRequest.setName("Spring Championship 2026");
        validRequest.setGameName("League of Legends");
        validRequest.setStartDate(LocalDate.now().plusDays(7));
        validRequest.setMaxTeams(16);
        validRequest.setPrizePool(new BigDecimal("10000.00"));
    }

    @Test
    void shouldCreateTournamentWithOpenStatus() {
        // Given
        Tournament savedTournament = new Tournament();
        savedTournament.setId(1L);
        savedTournament.setName(validRequest.getName());
        savedTournament.setGameName(validRequest.getGameName());
        savedTournament.setStartDate(validRequest.getStartDate());
        savedTournament.setStatus(TournamentStatus.OPEN);
        savedTournament.setMaxTeams(validRequest.getMaxTeams());
        savedTournament.setPrizePool(validRequest.getPrizePool());

        when(tournamentRepository.save(any(Tournament.class))).thenReturn(savedTournament);

        // When
        TournamentResponse response = tournamentService.createTournament(validRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Spring Championship 2026");
        assertThat(response.getStatus()).isEqualTo(TournamentStatus.OPEN);
        assertThat(response.getMaxTeams()).isEqualTo(16);

        verify(tournamentRepository, times(1)).save(any(Tournament.class));
    }

    @Test
    void shouldInitializeTournamentWithCorrectDefaults() {
        // Given
        Tournament savedTournament = new Tournament();
        savedTournament.setId(2L);
        savedTournament.setName(validRequest.getName());
        savedTournament.setGameName(validRequest.getGameName());
        savedTournament.setStartDate(validRequest.getStartDate());
        savedTournament.setStatus(TournamentStatus.OPEN);
        savedTournament.setMaxTeams(validRequest.getMaxTeams());
        savedTournament.setPrizePool(validRequest.getPrizePool());

        when(tournamentRepository.save(any(Tournament.class))).thenReturn(savedTournament);

        // When
        TournamentResponse response = tournamentService.createTournament(validRequest);

        // Then
        assertThat(response.getStatus()).isEqualTo(TournamentStatus.OPEN);
        assertThat(response.getPrizePool()).isEqualByComparingTo(new BigDecimal("10000.00"));
    }
}
