package com.gamehub.playerservice.repository;

import com.gamehub.playerservice.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {
    Optional<TeamMember> findByPlayerId(Long playerId);
    Optional<TeamMember> findByTeamIdAndPlayerId(Long teamId, Long playerId);
    List<TeamMember> findByTeamId(Long teamId);
    boolean existsByPlayerId(Long playerId);
}
