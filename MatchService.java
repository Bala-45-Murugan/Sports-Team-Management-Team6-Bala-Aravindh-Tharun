package com.sports.manager.service;

import com.sports.manager.dto.Dtos;
import com.sports.manager.entity.Match;
import com.sports.manager.entity.Team;
import com.sports.manager.exception.BadRequestException;
import com.sports.manager.exception.NotFoundException;
import com.sports.manager.repository.MatchRepository;
import com.sports.manager.repository.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class MatchService {

    private final MatchRepository matchRepo;
    private final TeamRepository teamRepo;

    public MatchService(MatchRepository matchRepo, TeamRepository teamRepo) {
        this.matchRepo = matchRepo;
        this.teamRepo = teamRepo;
    }

    public List<Match> findAll() { return matchRepo.findAllByOrderByScheduledAtAsc(); }

    public List<Match> schedule() {
        return matchRepo.findByStatusOrderByScheduledAtAsc(Match.MatchStatus.SCHEDULED);
    }

    public List<Match> results() {
        return matchRepo.findByStatusOrderByScheduledAtAsc(Match.MatchStatus.COMPLETED);
    }

    @Transactional
    public Match scheduleMatch(Dtos.MatchRequest req) {
        if (req.homeTeamId.equals(req.awayTeamId))
            throw new BadRequestException("Home and away teams must differ");
        Team home = teamRepo.findById(req.homeTeamId)
                .orElseThrow(() -> new NotFoundException("Home team not found"));
        Team away = teamRepo.findById(req.awayTeamId)
                .orElseThrow(() -> new NotFoundException("Away team not found"));
        Match m = new Match();
        m.setHomeTeam(home);
        m.setAwayTeam(away);
        m.setScheduledAt(req.scheduledAt);
        m.setVenue(req.venue);
        m.setStatus(Match.MatchStatus.SCHEDULED);
        return matchRepo.save(m);
    }

    @Transactional
    public Match recordResult(Long matchId, Dtos.MatchResultRequest req) {
        Match m = matchRepo.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match " + matchId + " not found"));
        if (m.getStatus() == Match.MatchStatus.COMPLETED)
            throw new BadRequestException("Match already completed");
        if (req.homeScore < 0 || req.awayScore < 0)
            throw new BadRequestException("Scores must be non-negative");
        m.setHomeScore(req.homeScore);
        m.setAwayScore(req.awayScore);
        m.setStatus(Match.MatchStatus.COMPLETED);

        Team home = m.getHomeTeam();
        Team away = m.getAwayTeam();
        if (home != null) home.setMatchesPlayed(home.getMatchesPlayed() + 1);
        if (away != null) away.setMatchesPlayed(away.getMatchesPlayed() + 1);

        if (req.homeScore > req.awayScore) {
            if (home != null) { home.setWins(home.getWins() + 1); home.setPoints(home.getPoints() + 3); }
            if (away != null) { away.setLosses(away.getLosses() + 1); }
        } else if (req.homeScore < req.awayScore) {
            if (away != null) { away.setWins(away.getWins() + 1); away.setPoints(away.getPoints() + 3); }
            if (home != null) { home.setLosses(home.getLosses() + 1); }
        } else {
            if (home != null) { home.setDraws(home.getDraws() + 1); home.setPoints(home.getPoints() + 1); }
            if (away != null) { away.setDraws(away.getDraws() + 1); away.setPoints(away.getPoints() + 1); }
        }
        if (home != null) teamRepo.save(home);
        if (away != null) teamRepo.save(away);
        return matchRepo.save(m);
    }

    public List<Team> pointsTable() {
        List<Team> all = teamRepo.findAll();
        all.sort(Comparator.comparingInt(Team::getPoints).reversed()
                .thenComparing(Comparator.comparingInt(Team::getWins).reversed()));
        return all;
    }
}
