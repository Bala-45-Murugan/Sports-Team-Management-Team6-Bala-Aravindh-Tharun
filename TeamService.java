package com.sports.manager.service;

import com.sports.manager.dto.Dtos;
import com.sports.manager.entity.PendingRequest;
import com.sports.manager.entity.Team;
import com.sports.manager.exception.BadRequestException;
import com.sports.manager.exception.NotFoundException;
import com.sports.manager.repository.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teamRepo;
    private final ApprovalService approvalService;

    public TeamService(TeamRepository teamRepo, ApprovalService approvalService) {
        this.teamRepo = teamRepo;
        this.approvalService = approvalService;
    }

    public List<Team> findAll() {
        return teamRepo.findAll();
    }

    public Team findById(Long id) {
        return teamRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Team " + id + " not found"));
    }

    public PendingRequest requestAdd(Dtos.TeamRequest req) {
        if (req == null || req.name == null || req.name.isBlank()) {
            throw new BadRequestException("Team name is required");
        }
        if (teamRepo.existsByNameIgnoreCase(req.name)) {
            throw new BadRequestException("Team '" + req.name + "' already exists");
        }
        Team t = new Team(req.name.trim(), req.city);
        return approvalService.createRequest(
                PendingRequest.ActionType.ADD,
                PendingRequest.EntityType.TEAM,
                null,
                t,
                "Add team: " + t.getName());
    }

    public PendingRequest requestDelete(Long id) {
        Team t = findById(id);
        return approvalService.createRequest(
                PendingRequest.ActionType.DELETE,
                PendingRequest.EntityType.TEAM,
                id,
                null,
                "Delete team: " + t.getName() + " (id=" + id + ")");
    }
}
