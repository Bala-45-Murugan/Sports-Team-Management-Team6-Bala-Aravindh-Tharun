package com.sports.manager.repository;

import com.sports.manager.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {
    List<Match> findByStatusOrderByScheduledAtAsc(Match.MatchStatus status);
    List<Match> findAllByOrderByScheduledAtAsc();
}
