package com.sports.manager.controller;

import com.sports.manager.dto.Dtos;
import com.sports.manager.entity.Match;
import com.sports.manager.entity.Team;
import com.sports.manager.service.MatchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public List<Match> list() { return matchService.findAll(); }

    @GetMapping("/schedule")
    public List<Match> schedule() { return matchService.schedule(); }

    @GetMapping("/results")
    public List<Match> results() { return matchService.results(); }

    @GetMapping("/points-table")
    public List<Team> pointsTable() { return matchService.pointsTable(); }

    @PostMapping
    public Match schedule(@Valid @RequestBody Dtos.MatchRequest req) {
        return matchService.scheduleMatch(req);
    }

    @PostMapping("/{id}/result")
    public Match result(@PathVariable Long id, @Valid @RequestBody Dtos.MatchResultRequest req) {
        return matchService.recordResult(id, req);
    }
}
