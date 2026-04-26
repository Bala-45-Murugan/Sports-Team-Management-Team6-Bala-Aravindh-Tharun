package com.sports.manager.controller;

import com.sports.manager.dto.Dtos;
import com.sports.manager.entity.PendingRequest;
import com.sports.manager.entity.Player;
import com.sports.manager.service.PlayerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/players")
@CrossOrigin
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping
    public List<Player> list() { return playerService.findAll(); }

    @GetMapping("/{id}")
    public Player get(@PathVariable Long id) { return playerService.findById(id); }

    @PostMapping
    public Map<String, Object> requestAdd(@Valid @RequestBody Dtos.PlayerRequest req) {
        PendingRequest pr = playerService.requestAdd(req);
        return Map.of("status", "PENDING", "requestId", pr.getRequestId(),
                "message", "Add player request submitted for admin approval");
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> requestDelete(@PathVariable Long id) {
        PendingRequest pr = playerService.requestDelete(id);
        return Map.of("status", "PENDING", "requestId", pr.getRequestId(),
                "message", "Delete player request submitted for admin approval");
    }
}
