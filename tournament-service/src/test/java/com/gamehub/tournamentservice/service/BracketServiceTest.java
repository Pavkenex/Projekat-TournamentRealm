package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.entity.*;
import com.gamehub.tournamentservice.exception.TournamentNotFoundException;
import com.gamehub.tournamentservice.repository.BracketRoundRepository;
import com.gamehub.tournamentservice.repository.MatchRepository;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BracketServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentTeamRepository tournamentTeamRepository;

    @Mock
    private BracketRoundRepository bracketRoundRepository;

    @Mock
    private MatchRepository matchRepository;

    @InjectMocks
    private BracketService bracketService;

    private Tournament tournament;

    @BeforeEach
    void setUp() {
        tournament = new Tournament();
        tournament.setId(1L);
        tournament.setName("Test Tournament");
        tournament.setGameName("Test Game");
        tournament.setStartDate(LocalDate.now().plusDays(7));
        tournament.setStatus(TournamentStatus.OPEN);
        tournament.setMaxTeams(8);
        tournament.setPrizePool(BigDecimal.valueOf(1000));
    }

    @Test
    void generateBracket_ShouldThrowException_WhenTournamentNotFound() {
        when(tournamentRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThrows(TournamentNotFoundException.class, () -> {
            bracketService.generateBracket(999L);
        });
    }

    @Test
    void generateBracket_ShouldThrowException_WhenLessThanTwoApprovedTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = new ArrayList<>();
        TournamentTeam team = new TournamentTeam();
        team.setTeamId(1L);
        team.setApproved(true);
        teams.add(team);
        
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            bracketService.generateBracket(1L);
        });
        
        assertTrue(exception.getMessage().contains("At least 2 approved teams"));
    }

    @Test
    void generateBracket_ShouldCreateCorrectNumberOfRounds_ForTwoTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(2);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        BracketRound savedRound = new BracketRound();
        savedRound.setId(1L);
        savedRound.setTournamentId(1L);
        savedRound.setRoundNumber(1);
        savedRound.setCreatedAt(LocalDateTime.now());

        when(bracketRoundRepository.save(any(BracketRound.class))).thenReturn(savedRound);
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        bracketService.generateBracket(1L);

        // For 2 teams, expect 1 round (final)
        verify(bracketRoundRepository, times(1)).save(any(BracketRound.class));
        verify(matchRepository, times(1)).save(any(Match.class));
        verify(tournamentRepository).save(argThat(t -> t.getStatus() == TournamentStatus.IN_PROGRESS));
    }

    @Test
    void generateBracket_ShouldCreateCorrectNumberOfRounds_ForFourTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(4);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        when(bracketRoundRepository.save(any(BracketRound.class))).thenAnswer(invocation -> {
            BracketRound round = invocation.getArgument(0);
            round.setId((long) round.getRoundNumber());
            round.setCreatedAt(LocalDateTime.now());
            return round;
        });
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> {
            Match match = invocation.getArgument(0);
            match.setId(1L);
            return match;
        });
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        bracketService.generateBracket(1L);

        // For 4 teams, expect 2 rounds (semi-final + final)
        verify(bracketRoundRepository, times(2)).save(any(BracketRound.class));
        // Round 1: 2 matches, Round 2: 1 match = 3 total
        verify(matchRepository, times(3)).save(any(Match.class));
    }

    @Test
    void generateBracket_ShouldCreateCorrectNumberOfRounds_ForEightTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(8);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        when(bracketRoundRepository.save(any(BracketRound.class))).thenAnswer(invocation -> {
            BracketRound round = invocation.getArgument(0);
            round.setId((long) round.getRoundNumber());
            round.setCreatedAt(LocalDateTime.now());
            return round;
        });
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> {
            Match match = invocation.getArgument(0);
            match.setId(1L);
            return match;
        });
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        bracketService.generateBracket(1L);

        // For 8 teams, expect 3 rounds (quarter + semi + final)
        verify(bracketRoundRepository, times(3)).save(any(BracketRound.class));
        // Round 1: 4, Round 2: 2, Round 3: 1 = 7 matches
        verify(matchRepository, times(7)).save(any(Match.class));
    }

    @Test
    void generateBracket_ShouldSetAllMatchesToScheduledStatus() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(4);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        when(bracketRoundRepository.save(any(BracketRound.class))).thenAnswer(invocation -> {
            BracketRound round = invocation.getArgument(0);
            round.setId((long) round.getRoundNumber());
            round.setCreatedAt(LocalDateTime.now());
            return round;
        });
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        bracketService.generateBracket(1L);

        verify(matchRepository, times(3)).save(argThat(match -> 
            match.getStatus().equals(MatchStatus.SCHEDULED.name())
        ));
    }

    @Test
    void generateBracket_ShouldUpdateTournamentStatusToInProgress() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(2);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        when(bracketRoundRepository.save(any(BracketRound.class))).thenAnswer(invocation -> {
            BracketRound round = invocation.getArgument(0);
            round.setId(1L);
            round.setCreatedAt(LocalDateTime.now());
            return round;
        });
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        bracketService.generateBracket(1L);

        verify(tournamentRepository).save(argThat(t -> t.getStatus() == TournamentStatus.IN_PROGRESS));
    }

    @Test
    void generateBracket_ShouldThrowException_WhenTeamCountIsNotPowerOfTwo_ThreeTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(3);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            bracketService.generateBracket(1L);
        });
        
        assertTrue(exception.getMessage().contains("power of two"));
        assertTrue(exception.getMessage().contains("3"));
    }

    @Test
    void generateBracket_ShouldThrowException_WhenTeamCountIsNotPowerOfTwo_FiveTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(5);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            bracketService.generateBracket(1L);
        });
        
        assertTrue(exception.getMessage().contains("power of two"));
        assertTrue(exception.getMessage().contains("5"));
    }

    @Test
    void generateBracket_ShouldThrowException_WhenTeamCountIsNotPowerOfTwo_SixTeams() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        
        List<TournamentTeam> teams = createApprovedTeams(6);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            bracketService.generateBracket(1L);
        });
        
        assertTrue(exception.getMessage().contains("power of two"));
        assertTrue(exception.getMessage().contains("6"));
    }

    @Test
    void generateBracket_ShouldThrowException_WhenBracketAlreadyExists() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        
        // Simulate existing bracket rounds
        List<BracketRound> existingRounds = new ArrayList<>();
        BracketRound existingRound = new BracketRound();
        existingRound.setId(1L);
        existingRound.setTournamentId(1L);
        existingRound.setRoundNumber(1);
        existingRounds.add(existingRound);
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(existingRounds);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            bracketService.generateBracket(1L);
        });
        
        assertTrue(exception.getMessage().contains("already exists"));
    }

    @Test
    void generateBracket_ShouldThrowException_WhenTournamentNotInOpenStatus() {
        tournament.setStatus(TournamentStatus.IN_PROGRESS);
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            bracketService.generateBracket(1L);
        });
        
        assertTrue(exception.getMessage().contains("OPEN") || 
                   exception.getMessage().contains("status"));
    }

    @Test
    void generateBracket_ShouldUseDeterministicTeamOrdering() {
        when(tournamentRepository.findById(1L)).thenReturn(Optional.of(tournament));
        when(bracketRoundRepository.findByTournamentId(1L)).thenReturn(new ArrayList<>());
        
        List<TournamentTeam> teams = createApprovedTeams(4);
        when(tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(1L)).thenReturn(teams);

        when(bracketRoundRepository.save(any(BracketRound.class))).thenAnswer(invocation -> {
            BracketRound round = invocation.getArgument(0);
            round.setId((long) round.getRoundNumber());
            round.setCreatedAt(LocalDateTime.now());
            return round;
        });
        when(matchRepository.save(any(Match.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(tournament);

        bracketService.generateBracket(1L);

        // Verify ordered query was called
        verify(tournamentTeamRepository).findByTournamentIdAndApprovedTrueOrderByIdAsc(1L);
    }

    private List<TournamentTeam> createApprovedTeams(int count) {
        List<TournamentTeam> teams = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            TournamentTeam team = new TournamentTeam();
            team.setId((long) i);
            team.setTeamId((long) i);
            team.setTournament(tournament);
            team.setApproved(true);
            teams.add(team);
        }
        return teams;
    }
}
