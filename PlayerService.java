package com.sports.manager.service;

import com.sports.manager.dto.Dtos;
import com.sports.manager.entity.PendingRequest;
import com.sports.manager.entity.Player;
import com.sports.manager.exception.BadRequestException;
import com.sports.manager.exception.NotFoundException;
import com.sports.manager.repository.PlayerRepository;
import com.sports.manager.repository.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PlayerService {

    private final PlayerRepository playerRepo;
    private final TeamRepository teamRepo;
    private final ApprovalService approvalService;

    public PlayerService(PlayerRepository playerRepo, TeamRepository teamRepo, ApprovalService approvalService) {
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
        this.approvalService = approvalService;
    }

    public List<Player> findAll() { return playerRepo.findAll(); }

    public Player findById(Long id) {
        return playerRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Player " + id + " not found"));
    }

    public PendingRequest requestAdd(Dtos.PlayerRequest req) {
        if (req == null || req.name == null || req.name.isBlank())
            throw new BadRequestException("Player name is required");
        if (req.teamId == null) throw new BadRequestException("teamId is required");
        if (!teamRepo.existsById(req.teamId))
            throw new BadRequestException("Team " + req.teamId + " does not exist");

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", req.name.trim());
        payload.put("position", req.position);
        payload.put("jerseyNumber", req.jerseyNumber);
        payload.put("age", req.age);
        payload.put("teamId", req.teamId);

        return approvalService.createRequest(
                PendingRequest.ActionType.ADD,
                PendingRequest.EntityType.PLAYER,
                null,
                payload,
                "Add player: " + req.name + " to team " + req.teamId);
    }

    public PendingRequest requestDelete(Long id) {
        Player p = findById(id);
        return approvalService.createRequest(
                PendingRequest.ActionType.DELETE,
                PendingRequest.EntityType.PLAYER,
                id,
                null,
                "Delete player: " + p.getName() + " (id=" + id + ")");
    }
}
