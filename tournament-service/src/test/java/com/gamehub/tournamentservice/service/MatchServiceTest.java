package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.client.PlayerServiceClient;
import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
import com.gamehub.tournamentservice.client.dto.UpdatePlayerStatsRequest;
import com.gamehub.tournamentservice.dto.MatchCompletionRequest;
import com.gamehub.tournamentservice.dto.MatchResponse;
import com.gamehub.tournamentservice.entity.Match;
import com.gamehub.tournamentservice.entity.MatchStatus;
import com.gamehub.tournamentservice.exception.MatchNotFoundException;
import com.gamehub.tournamentservice.repository.MatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private TournamentLifecycleService tournamentLifecycleService;

    @Mock
    private PlayerServiceClient playerServiceClient;

    @InjectMocks
    private MatchService matchService;

    private Match match;

    @BeforeEach
    void setUp() {
        match = new Match();
        match.setId(1L);
        match.setTournamentId(1L);
        match.setRoundNumber(1);
        match.setTeamAId(1L);
        match.setTeamBId(2L);
        match.setStatus(MatchStatus.SCHEDULED.name());

        TeamLookupResponse teamA = new TeamLookupResponse();
        teamA.setId(1L);
        teamA.setOwnerId(11L);
        TeamLookupResponse teamB = new TeamLookupResponse();
        teamB.setId(2L);
        teamB.setOwnerId(22L);

        lenient().when(playerServiceClient.getTeamById(1L)).thenReturn(teamA);
        lenient().when(playerServiceClient.getTeamById(2L)).thenReturn(teamB);
    }

    @Test
    void completeMatch_ShouldThrowException_WhenMatchNotFound() {
        when(matchRepository.findById(anyLong())).thenReturn(Optional.empty());

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(1);

        assertThrows(MatchNotFoundException.class, () -> {
            matchService.completeMatch(999L, request);
        });
    }

    @Test
    void completeMatch_ShouldThrowException_WhenScoresAreEqual() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(2);
        request.setScoreB(2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            matchService.completeMatch(1L, request);
        });

        assertTrue(exception.getMessage().contains("Tie games are not allowed"));
    }

    @Test
    void completeMatch_ShouldSetWinnerToTeamA_WhenTeamAScoreIsHigher() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(5);
        request.setScoreB(2);

        MatchResponse response = matchService.completeMatch(1L, request);

        assertNotNull(response);
        assertEquals(5, response.getScoreA());
        assertEquals(2, response.getScoreB());
        assertEquals(1L, response.getWinnerTeamId());
        assertEquals(MatchStatus.COMPLETED.name(), response.getStatus());
    }

    @Test
    void completeMatch_ShouldSetWinnerToTeamB_WhenTeamBScoreIsHigher() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(1);
        request.setScoreB(4);

        MatchResponse response = matchService.completeMatch(1L, request);

        assertNotNull(response);
        assertEquals(1, response.getScoreA());
        assertEquals(4, response.getScoreB());
        assertEquals(2L, response.getWinnerTeamId());
        assertEquals(MatchStatus.COMPLETED.name(), response.getStatus());
    }

    @Test
    void completeMatch_ShouldPersistScoresAndStatus() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(0);

        matchService.completeMatch(1L, request);

        verify(matchRepository).save(argThat(m -> 
            m.getScoreA() == 3 &&
            m.getScoreB() == 0 &&
            m.getWinnerTeamId() == 1L &&
            m.getStatus().equals(MatchStatus.COMPLETED.name())
        ));
    }

    @Test
    void completeMatch_ShouldTriggerTournamentLifecycleCheck() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(2);
        request.setScoreB(1);

        matchService.completeMatch(1L, request);

        verify(tournamentLifecycleService).checkAndCloseTournamentIfFinalCompleted(1L);
    }

        @Test
        void completeMatch_ShouldTriggerPlayerStatsUpdateForBothTeams() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
            .thenReturn(List.of(match));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
            .thenReturn(List.of());

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(4);
        request.setScoreB(1);

        matchService.completeMatch(1L, request);

        verify(playerServiceClient, times(2)).updatePlayerStats(any(UpdatePlayerStatsRequest.class));
        }

        @Test
        void completeMatch_ShouldNotFailWhenPlayerServiceUnavailable() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
            .thenReturn(List.of(match));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
            .thenReturn(List.of());
        when(playerServiceClient.getTeamById(anyLong())).thenThrow(new RuntimeException("player down"));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(2);
        request.setScoreB(1);

        MatchResponse response = matchService.completeMatch(1L, request);

        assertNotNull(response);
        verify(tournamentLifecycleService).checkAndCloseTournamentIfFinalCompleted(1L);
        }

    @Test
    void completeMatch_ShouldThrowException_WhenMatchAlreadyCompleted() {
        match.setStatus(MatchStatus.COMPLETED.name());
        match.setWinnerTeamId(1L);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(1);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            matchService.completeMatch(1L, request);
        });

        assertTrue(exception.getMessage().contains("already completed"));
    }

    @Test
    void getMatchById_ShouldReturnMatch_WhenExists() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        MatchResponse response = matchService.getMatchById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(1L, response.getTournamentId());
        assertEquals(1, response.getRoundNumber());
    }

    @Test
    void getMatchById_ShouldThrowException_WhenNotFound() {
        when(matchRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThrows(MatchNotFoundException.class, () -> {
            matchService.getMatchById(999L);
        });
    }

    @Test
    void completeMatch_ShouldThrowException_WhenTeamAIsMissing() {
        match.setTeamAId(null);
        match.setTeamBId(2L);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(1);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            matchService.completeMatch(1L, request);
        });

        assertTrue(exception.getMessage().contains("both participants must be present"));
    }

    @Test
    void completeMatch_ShouldThrowException_WhenTeamBIsMissing() {
        match.setTeamAId(1L);
        match.setTeamBId(null);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(1);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            matchService.completeMatch(1L, request);
        });

        assertTrue(exception.getMessage().contains("both participants must be present"));
    }

    @Test
    void completeMatch_ShouldPropagateWinnerToTeamA_WhenMatchIndexIsEven() {
        // Setup: Round 1 has 2 matches, Round 2 has 1 match
        // Match 0 (even) winner should go to teamA of next round match
        Match match1 = new Match();
        match1.setId(1L);
        match1.setTournamentId(1L);
        match1.setRoundNumber(1);
        match1.setTeamAId(1L);
        match1.setTeamBId(2L);
        match1.setStatus(MatchStatus.SCHEDULED.name());

        Match match2 = new Match();
        match2.setId(2L);
        match2.setTournamentId(1L);
        match2.setRoundNumber(1);
        match2.setTeamAId(3L);
        match2.setTeamBId(4L);
        match2.setStatus(MatchStatus.SCHEDULED.name());

        Match finalMatch = new Match();
        finalMatch.setId(3L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.SCHEDULED.name());

        when(matchRepository.findById(1L)).thenReturn(Optional.of(match1));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
                .thenReturn(Arrays.asList(match1, match2));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
                .thenReturn(Arrays.asList(finalMatch));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(1);

        matchService.completeMatch(1L, request);

        verify(matchRepository).save(argThat(m -> 
            m.getId().equals(3L) && m.getTeamAId().equals(1L)
        ));
    }

    @Test
    void completeMatch_ShouldPropagateWinnerToTeamB_WhenMatchIndexIsOdd() {
        // Setup: Round 1 has 2 matches, Round 2 has 1 match
        // Match 1 (odd) winner should go to teamB of next round match
        Match match1 = new Match();
        match1.setId(1L);
        match1.setTournamentId(1L);
        match1.setRoundNumber(1);
        match1.setTeamAId(1L);
        match1.setTeamBId(2L);
        match1.setStatus(MatchStatus.SCHEDULED.name());

        Match match2 = new Match();
        match2.setId(2L);
        match2.setTournamentId(1L);
        match2.setRoundNumber(1);
        match2.setTeamAId(3L);
        match2.setTeamBId(4L);
        match2.setStatus(MatchStatus.SCHEDULED.name());

        Match finalMatch = new Match();
        finalMatch.setId(3L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.SCHEDULED.name());

        when(matchRepository.findById(2L)).thenReturn(Optional.of(match2));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
                .thenReturn(Arrays.asList(match1, match2));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
                .thenReturn(Arrays.asList(finalMatch));

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(5);
        request.setScoreB(2);

        matchService.completeMatch(2L, request);

        verify(matchRepository).save(argThat(m -> 
            m.getId().equals(3L) && m.getTeamBId().equals(3L)
        ));
    }

    @Test
    void completeMatch_ShouldNotPropagate_WhenInFinalRound() {
        // Setup: Only 1 round with 1 match (final)
        Match finalMatch = new Match();
        finalMatch.setId(1L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(1);
        finalMatch.setTeamAId(1L);
        finalMatch.setTeamBId(2L);
        finalMatch.setStatus(MatchStatus.SCHEDULED.name());

        when(matchRepository.findById(1L)).thenReturn(Optional.of(finalMatch));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
                .thenReturn(Arrays.asList(finalMatch));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
                .thenReturn(Arrays.asList()); // No next round

        MatchCompletionRequest request = new MatchCompletionRequest();
        request.setScoreA(3);
        request.setScoreB(1);

        matchService.completeMatch(1L, request);

        // Verify only the current match was saved (not trying to save next round match)
        verify(matchRepository, times(1)).save(any(Match.class));
    }

    @Test
    void completeMatch_ShouldPropagateBothWinnersToFinal() {
        // Test complete bracket: 4 teams, 2 rounds
        // Round 1: Match 0 (Team1 vs Team2), Match 1 (Team3 vs Team4)
        // Round 2: Match 2 (Winner0 vs Winner1)
        
        Match match1 = new Match();
        match1.setId(1L);
        match1.setTournamentId(1L);
        match1.setRoundNumber(1);
        match1.setTeamAId(1L);
        match1.setTeamBId(2L);
        match1.setStatus(MatchStatus.SCHEDULED.name());

        Match match2 = new Match();
        match2.setId(2L);
        match2.setTournamentId(1L);
        match2.setRoundNumber(1);
        match2.setTeamAId(3L);
        match2.setTeamBId(4L);
        match2.setStatus(MatchStatus.SCHEDULED.name());

        Match finalMatch = new Match();
        finalMatch.setId(3L);
        finalMatch.setTournamentId(1L);
        finalMatch.setRoundNumber(2);
        finalMatch.setStatus(MatchStatus.SCHEDULED.name());

        // Complete first match - Team 1 wins
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match1));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
                .thenReturn(Arrays.asList(match1, match2));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
                .thenReturn(Arrays.asList(finalMatch));

        MatchCompletionRequest request1 = new MatchCompletionRequest();
        request1.setScoreA(3);
        request1.setScoreB(1);

        matchService.completeMatch(1L, request1);

        // Verify Team 1 propagated to teamA of final
        verify(matchRepository).save(argThat(m -> 
            m.getId().equals(3L) && m.getTeamAId() != null && m.getTeamAId().equals(1L)
        ));

        // Complete second match - Team 3 wins
        reset(matchRepository);
        when(matchRepository.findById(2L)).thenReturn(Optional.of(match2));
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 1))
                .thenReturn(Arrays.asList(match1, match2));
        when(matchRepository.findByTournamentIdAndRoundNumberOrderById(1L, 2))
                .thenReturn(Arrays.asList(finalMatch));

        MatchCompletionRequest request2 = new MatchCompletionRequest();
        request2.setScoreA(5);
        request2.setScoreB(2);

        matchService.completeMatch(2L, request2);

        // Verify Team 3 propagated to teamB of final
        verify(matchRepository).save(argThat(m -> 
            m.getId().equals(3L) && m.getTeamBId() != null && m.getTeamBId().equals(3L)
        ));
    }
}
