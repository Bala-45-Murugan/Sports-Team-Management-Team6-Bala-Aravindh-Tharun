package com.sports.manager.repository;

import com.sports.manager.entity.PendingRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PendingRequestRepository extends JpaRepository<PendingRequest, Long> {
    Optional<PendingRequest> findByApprovalToken(String approvalToken);
    List<PendingRequest> findByStatusOrderByCreatedAtDesc(PendingRequest.RequestStatus status);
}
