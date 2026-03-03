package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.client.PlayerServiceClient;
import com.gamehub.tournamentservice.client.RewardServiceClient;
import com.gamehub.tournamentservice.client.dto.RewardResponse;
import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
import com.gamehub.tournamentservice.entity.*;
import com.gamehub.tournamentservice.repository.BracketRoundRepository;
import com.gamehub.tournamentservice.repository.MatchRepository;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TournamentLifecycleServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private BracketRoundRepository bracketRoundRepository;

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private PlayerServiceClient playerServiceClient;

    @Mock
    private RewardServiceClient rewardServiceClient;

    @InjectMocks
    private TournamentLifecycleService tournamentLifecycleService;

    private Tournament tournament;

    @BeforeEach
    void setUp() {
        tournament = new Tournament();
        tournament.setId(1L);
        tournament.setName("Test Tournament");
        tournament.setGameName("Test Game");
        tournament.setStartDate(LocalDate.now().plusDays(7));
        tournament.setStatus(TournamentStatus.IN_PROGRESS);
        tournament.setMaxTeams(4);
        tournament.setPrizePool(BigDecimal.valueOf(1000));
    }

    @Test
    void checkAndCloseTournament_ShouldDoNothing_WhenTournamentNotFound() {
        when(tournamentRepository.findById(999L)).thenReturn(Optional.empty());

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(999L);

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void checkAndCloseTournament_ShouldDoNothing_WhenTournamentAlreadyFinished() {
        tournament.setStatus(TournamentStatus.FINISHED);
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(bracketRoundRepository, never()).findByTournamentIdOrderByRoundNumberDesc(anyLong());
    }

    @Test
    void checkAndCloseTournament_ShouldDoNothing_WhenNoRoundsExist() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(Collections.emptyList());

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void checkAndCloseTournament_ShouldDoNothing_WhenFinalMatchNotCompleted() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        BracketRound finalRound = new BracketRound();
        finalRound.setRoundNumber(2);
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(Arrays.asList(finalRound));

        Match finalMatch = new Match();
        finalMatch.setId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.SCHEDULED.name());
        when(matchRepository.findByTournamentIdAndRoundNumber(1L, 2)).thenReturn(Arrays.asList(finalMatch));

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void checkAndCloseTournament_ShouldCloseTournament_WhenFinalMatchCompleted() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        BracketRound finalRound = new BracketRound();
        finalRound.setRoundNumber(2);
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(Arrays.asList(finalRound));

        Match finalMatch = new Match();
        finalMatch.setId(1L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.COMPLETED.name());
        finalMatch.setWinnerTeamId(1L);
        when(matchRepository.findByTournamentIdAndRoundNumber(1L, 2)).thenReturn(Arrays.asList(finalMatch));

        TeamLookupResponse winnerTeam = new TeamLookupResponse();
        winnerTeam.setId(1L);
        winnerTeam.setOwnerId(77L);
        when(playerServiceClient.getTeamById(1L)).thenReturn(winnerTeam);

        RewardResponse rewardResponse = new RewardResponse();
        rewardResponse.setId(10L);
        when(rewardServiceClient.initializeReward(any())).thenReturn(rewardResponse);

        when(tournamentRepository.save(any(Tournament.class))).thenAnswer(invocation -> invocation.getArgument(0));

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(tournamentRepository).save(argThat(t -> t.getStatus() == TournamentStatus.FINISHED));
        verify(rewardServiceClient).initializeReward(any());
        verify(rewardServiceClient).distributeReward(any());
    }

    @Test
    void checkAndCloseTournament_ShouldNotClose_WhenMultipleMatchesInFinalAndNotAllCompleted() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        BracketRound finalRound = new BracketRound();
        finalRound.setRoundNumber(1);
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(Arrays.asList(finalRound));

        Match match1 = new Match();
        match1.setId(1L);
        match1.setRoundNumber(1);
        match1.setStatus(MatchStatus.COMPLETED.name());

        Match match2 = new Match();
        match2.setId(2L);
        match2.setRoundNumber(1);
        match2.setStatus(MatchStatus.SCHEDULED.name());

        when(matchRepository.findByTournamentIdAndRoundNumber(1L, 1)).thenReturn(Arrays.asList(match1, match2));

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(tournamentRepository, never()).save(any(Tournament.class));
    }

    @Test
    void checkAndCloseTournament_ShouldClose_WhenAllMatchesInFinalRoundCompleted() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        BracketRound finalRound = new BracketRound();
        finalRound.setRoundNumber(1);
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(Arrays.asList(finalRound));

        Match match1 = new Match();
        match1.setId(1L);
        match1.setTournamentId(1L);
        match1.setRoundNumber(1);
        match1.setStatus(MatchStatus.COMPLETED.name());
        match1.setWinnerTeamId(1L);

        // In case of single final match
        when(matchRepository.findByTournamentIdAndRoundNumber(1L, 1)).thenReturn(Arrays.asList(match1));
        when(tournamentRepository.save(any(Tournament.class))).thenAnswer(invocation -> invocation.getArgument(0));

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(tournamentRepository).save(argThat(t -> t.getStatus() == TournamentStatus.FINISHED));
    }

    @Test
    void checkAndCloseTournament_ShouldStillClose_WhenRewardServiceUnavailable() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        BracketRound finalRound = new BracketRound();
        finalRound.setRoundNumber(2);
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(List.of(finalRound));

        Match finalMatch = new Match();
        finalMatch.setId(1L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.COMPLETED.name());
        finalMatch.setWinnerTeamId(1L);
        when(matchRepository.findByTournamentIdAndRoundNumber(1L, 2)).thenReturn(List.of(finalMatch));

        TeamLookupResponse winnerTeam = new TeamLookupResponse();
        winnerTeam.setId(1L);
        winnerTeam.setOwnerId(77L);
        when(playerServiceClient.getTeamById(1L)).thenReturn(winnerTeam);
        when(rewardServiceClient.initializeReward(any())).thenThrow(new RuntimeException("reward down"));

        when(tournamentRepository.save(any(Tournament.class))).thenAnswer(invocation -> invocation.getArgument(0));

        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(1L);

        verify(tournamentRepository).save(argThat(t -> t.getStatus() == TournamentStatus.FINISHED));
    }

    @Test
    void isWinnerPlayer_ShouldReturnTrue_WhenPlayerOwnsWinningTeam() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        BracketRound finalRound = new BracketRound();
        finalRound.setRoundNumber(2);
        when(bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(1L)).thenReturn(List.of(finalRound));

        Match finalMatch = new Match();
        finalMatch.setId(99L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.COMPLETED.name());
        finalMatch.setWinnerTeamId(5L);
        when(matchRepository.findByTournamentIdAndRoundNumber(1L, 2)).thenReturn(List.of(finalMatch));

        TeamLookupResponse winnerTeam = new TeamLookupResponse();
        winnerTeam.setId(5L);
        winnerTeam.setOwnerId(500L);
        when(playerServiceClient.getTeamById(5L)).thenReturn(winnerTeam);

        assertTrue(tournamentLifecycleService.isWinnerPlayer(1L, 500L));
        assertFalse(tournamentLifecycleService.isWinnerPlayer(1L, 501L));
    }
}
