package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.dto.TeamRegistrationRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationResponse;
import com.gamehub.tournamentservice.dto.TournamentCreateRequest;
import com.gamehub.tournamentservice.dto.TournamentResponse;
import com.gamehub.tournamentservice.entity.Tournament;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import com.gamehub.tournamentservice.entity.TournamentTeam;
import com.gamehub.tournamentservice.exception.TournamentFullException;
import com.gamehub.tournamentservice.exception.TournamentNotFoundException;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import com.gamehub.tournamentservice.repository.TournamentTeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TournamentTeamRepository tournamentTeamRepository;

    public TournamentService(TournamentRepository tournamentRepository,
                             TournamentTeamRepository tournamentTeamRepository) {
        this.tournamentRepository = tournamentRepository;
        this.tournamentTeamRepository = tournamentTeamRepository;
    }

    @Transactional
    public TournamentResponse createTournament(TournamentCreateRequest request) {
        Tournament tournament = new Tournament();
        tournament.setName(request.getName());
        tournament.setGameName(request.getGameName());
        tournament.setStartDate(request.getStartDate());
        tournament.setStatus(TournamentStatus.OPEN);
        tournament.setMaxTeams(request.getMaxTeams());
        tournament.setPrizePool(request.getPrizePool());

        Tournament saved = tournamentRepository.save(tournament);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public TournamentResponse getTournamentById(Long id) {
        Tournament tournament = tournamentRepository.findById(id)
                .orElseThrow(() -> new TournamentNotFoundException("Tournament not found with id: " + id));
        return mapToResponse(tournament);
    }

    @Transactional
    public TeamRegistrationResponse registerTeam(Long tournamentId, TeamRegistrationRequest request) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new TournamentNotFoundException("Tournament not found with id: " + tournamentId));

        long currentTeamCount = tournamentTeamRepository.countByTournamentId(tournamentId);
        if (currentTeamCount >= tournament.getMaxTeams()) {
            throw new TournamentFullException("Tournament is full. Maximum teams: " + tournament.getMaxTeams());
        }

        TournamentTeam tournamentTeam = new TournamentTeam();
        tournamentTeam.setTournament(tournament);
        tournamentTeam.setTeamId(request.getTeamId());
        tournamentTeam.setApproved(false);

        TournamentTeam saved = tournamentTeamRepository.save(tournamentTeam);
        return mapToRegistrationResponse(saved);
    }

    private TournamentResponse mapToResponse(Tournament tournament) {
        TournamentResponse response = new TournamentResponse();
        response.setId(tournament.getId());
        response.setName(tournament.getName());
        response.setGameName(tournament.getGameName());
        response.setStartDate(tournament.getStartDate());
        response.setStatus(tournament.getStatus());
        response.setMaxTeams(tournament.getMaxTeams());
        response.setPrizePool(tournament.getPrizePool());
        return response;
    }

    private TeamRegistrationResponse mapToRegistrationResponse(TournamentTeam tournamentTeam) {
        TeamRegistrationResponse response = new TeamRegistrationResponse();
        response.setId(tournamentTeam.getId());
        response.setTournamentId(tournamentTeam.getTournament().getId());
        response.setTeamId(tournamentTeam.getTeamId());
        response.setApproved(tournamentTeam.getApproved());
        return response;
    }
}
