package com.talenthub.recruiter.dto;

import com.talenthub.recruiter.entity.Recruiter;

import java.time.Instant;
import java.util.UUID;

public record RecruiterResponse(
        UUID id,
        UUID tenantId,
        UUID membershipId,
        String jobTitle,
        String phone,
        Instant createdAt,
        Instant updatedAt
) {
    public static RecruiterResponse from(Recruiter recruiter) {
        return new RecruiterResponse(
                recruiter.getId(),
                recruiter.getTenant().getId(),
                recruiter.getMembership().getId(),
                recruiter.getJobTitle(),
                recruiter.getPhone(),
                recruiter.getCreatedAt(),
                recruiter.getUpdatedAt()
        );
    }
}