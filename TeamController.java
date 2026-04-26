package com.sports.manager.controller;

import com.sports.manager.dto.Dtos;
import com.sports.manager.entity.PendingRequest;
import com.sports.manager.entity.Team;
import com.sports.manager.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teams")
@CrossOrigin
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public List<Team> list() { return teamService.findAll(); }

    @GetMapping("/{id}")
    public Team get(@PathVariable Long id) { return teamService.findById(id); }

    @PostMapping
    public Map<String, Object> requestAdd(@Valid @RequestBody Dtos.TeamRequest req) {
        PendingRequest pr = teamService.requestAdd(req);
        return Map.of("status", "PENDING", "requestId", pr.getRequestId(),
                "message", "Add team request submitted for admin approval");
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> requestDelete(@PathVariable Long id) {
        PendingRequest pr = teamService.requestDelete(id);
        return Map.of("status", "PENDING", "requestId", pr.getRequestId(),
                "message", "Delete team request submitted for admin approval");
    }
}
