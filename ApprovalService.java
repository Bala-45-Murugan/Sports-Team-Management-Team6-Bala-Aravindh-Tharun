package com.sports.manager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sports.manager.entity.PendingRequest;
import com.sports.manager.entity.Player;
import com.sports.manager.entity.Team;
import com.sports.manager.exception.NotFoundException;
import com.sports.manager.repository.MatchRepository;
import com.sports.manager.repository.PendingRequestRepository;
import com.sports.manager.repository.PlayerRepository;
import com.sports.manager.repository.TeamRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ApprovalService {

    private static final Logger log = LoggerFactory.getLogger(ApprovalService.class);

    private final PendingRequestRepository requestRepo;
    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;
    private final MatchRepository matchRepo;
    private final EmailService emailService;
    private final ObjectMapper mapper = new ObjectMapper();

    public ApprovalService(PendingRequestRepository requestRepo, TeamRepository teamRepo,
                           PlayerRepository playerRepo, MatchRepository matchRepo,
                           EmailService emailService) {
        this.requestRepo = requestRepo;
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.matchRepo = matchRepo;
        this.emailService = emailService;
    }

    @Transactional
    public PendingRequest createRequest(PendingRequest.ActionType action,
                                        PendingRequest.EntityType entityType,
                                        Long entityId,
                                        Object payload,
                                        String description) {
        PendingRequest req = new PendingRequest();
        req.setActionType(action);
        req.setEntityType(entityType);
        req.setEntityId(entityId);
        req.setStatus(PendingRequest.RequestStatus.PENDING);
        req.setDescription(description);
        req.setApprovalToken(UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        try {
            req.setPayloadJson(payload == null ? null : mapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("Failed to serialize payload", e);
        }
        req.setCreatedAt(LocalDateTime.now());
        req = requestRepo.save(req);
        emailService.sendApprovalRequest(req.getRequestId(), req.getApprovalToken(), description);
        return req;
    }

    public List<PendingRequest> listAll() {
        return requestRepo.findAll();
    }

    public List<PendingRequest> listPending() {
        return requestRepo.findByStatusOrderByCreatedAtDesc(PendingRequest.RequestStatus.PENDING);
    }

    @Transactional
    public PendingRequest decideById(Long id, boolean approve) {
        PendingRequest req = requestRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Request " + id + " not found"));
        return apply(req, approve);
    }

    @Transactional
    public PendingRequest decideByToken(String token, boolean approve) {
        PendingRequest req = requestRepo.findByApprovalToken(token)
                .orElseThrow(() -> new NotFoundException("Request with token not found"));
        return apply(req, approve);
    }

    private PendingRequest apply(PendingRequest req, boolean approve) {
        if (req.getStatus() != PendingRequest.RequestStatus.PENDING) {
            log.info("Request {} already resolved with status {}", req.getRequestId(), req.getStatus());
            return req;
        }
        if (!approve) {
            req.setStatus(PendingRequest.RequestStatus.REJECTED);
            req.setResolvedAt(LocalDateTime.now());
            PendingRequest saved = requestRepo.save(req);
            emailService.sendNotification(emailService.getAdminEmail(),
                    "[Request #" + saved.getRequestId() + "] REJECTED",
                    "The following request was REJECTED:\n\n" + saved.getDescription());
            return saved;
        }
        try {
            executeAction(req);
            req.setStatus(PendingRequest.RequestStatus.APPROVED);
            req.setResolvedAt(LocalDateTime.now());
        } catch (Exception e) {
            log.error("Failed to execute approved action for request {}", req.getRequestId(), e);
            req.setStatus(PendingRequest.RequestStatus.REJECTED);
            req.setDescription((req.getDescription() == null ? "" : req.getDescription())
                    + " | execution error: " + e.getMessage());
            req.setResolvedAt(LocalDateTime.now());
        }
        PendingRequest saved = requestRepo.save(req);
        emailService.sendNotification(emailService.getAdminEmail(),
                "[Request #" + saved.getRequestId() + "] " + saved.getStatus(),
                "The following request was " + saved.getStatus() + ":\n\n" + saved.getDescription());
        return saved;
    }

    private void executeAction(PendingRequest req) throws Exception {
        switch (req.getEntityType()) {
            case TEAM -> handleTeam(req);
            case PLAYER -> handlePlayer(req);
        }
    }

    private void handleTeam(PendingRequest req) throws Exception {
        if (req.getActionType() == PendingRequest.ActionType.ADD) {
            Team t = mapper.readValue(req.getPayloadJson(), Team.class);
            t.setId(null);
            teamRepo.save(t);
        } else {
            Long id = req.getEntityId();
            Team team = teamRepo.findById(id)
                    .orElseThrow(() -> new NotFoundException("Team " + id + " not found"));
            // Detach matches referencing this team to avoid FK crash
            matchRepo.findAll().forEach(m -> {
                boolean changed = false;
                if (m.getHomeTeam() != null && m.getHomeTeam().getId().equals(id)) {
                    m.setHomeTeam(null); changed = true;
                }
                if (m.getAwayTeam() != null && m.getAwayTeam().getId().equals(id)) {
                    m.setAwayTeam(null); changed = true;
                }
                if (changed) matchRepo.save(m);
            });
            // Detach players (will be deleted via cascade if you prefer; here we null team)
            team.getPlayers().forEach(p -> p.setTeam(null));
            teamRepo.delete(team);
        }
    }

    private void handlePlayer(PendingRequest req) throws Exception {
        if (req.getActionType() == PendingRequest.ActionType.ADD) {
            // payload contains: name, position, jerseyNumber, age, teamId
            var node = mapper.readTree(req.getPayloadJson());
            Player p = new Player();
            p.setName(node.path("name").asText(null));
            p.setPosition(node.hasNonNull("position") ? node.get("position").asText() : null);
            p.setJerseyNumber(node.hasNonNull("jerseyNumber") ? node.get("jerseyNumber").asInt() : null);
            p.setAge(node.hasNonNull("age") ? node.get("age").asInt() : null);
            Long teamId = node.path("teamId").asLong();
            Team t = teamRepo.findById(teamId)
                    .orElseThrow(() -> new NotFoundException("Team " + teamId + " not found"));
            p.setTeam(t);
            playerRepo.save(p);
        } else {
            Long id = req.getEntityId();
            Player p = playerRepo.findById(id)
                    .orElseThrow(() -> new NotFoundException("Player " + id + " not found"));
            playerRepo.delete(p);
        }
    }
}
