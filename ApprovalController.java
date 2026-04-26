package com.sports.manager.controller;

import com.sports.manager.entity.PendingRequest;
import com.sports.manager.service.ApprovalService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@CrossOrigin
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping
    public List<PendingRequest> all() { return approvalService.listAll(); }

    @GetMapping("/pending")
    public List<PendingRequest> pending() { return approvalService.listPending(); }

    /** Manual approve/reject endpoint (also useful for testing without email). */
    @PostMapping("/{id}/decision")
    public PendingRequest decide(@PathVariable Long id, @RequestParam("approve") boolean approve) {
        return approvalService.decideById(id, approve);
    }

    /** Web link the admin can click from the approval email if they prefer. */
    @GetMapping("/approve/{token}")
    public PendingRequest approveLink(@PathVariable String token) {
        return approvalService.decideByToken(token, true);
    }

    @GetMapping("/reject/{token}")
    public PendingRequest rejectLink(@PathVariable String token) {
        return approvalService.decideByToken(token, false);
    }
}
