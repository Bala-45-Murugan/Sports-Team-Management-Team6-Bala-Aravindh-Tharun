package com.sports.manager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class Dtos {

    public static class TeamRequest {
        @NotBlank public String name;
        public String city;
    }

    public static class PlayerRequest {
        @NotBlank public String name;
        public String position;
        public Integer jerseyNumber;
        public Integer age;
        @NotNull public Long teamId;
    }

    public static class MatchRequest {
        @NotNull public Long homeTeamId;
        @NotNull public Long awayTeamId;
        @NotNull public LocalDateTime scheduledAt;
        public String venue;
    }

    public static class MatchResultRequest {
        @NotNull public Integer homeScore;
        @NotNull public Integer awayScore;
    }

    public static class ApprovalResponse {
        public Long requestId;
        public String status;
        public String message;

        public ApprovalResponse(Long requestId, String status, String message) {
            this.requestId = requestId;
            this.status = status;
            this.message = message;
        }
    }
}
