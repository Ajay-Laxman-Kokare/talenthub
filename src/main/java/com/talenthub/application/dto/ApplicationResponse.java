
package com.talenthub.application.dto;

import com.talenthub.application.entity.Application;
import com.talenthub.application.entity.ApplicationStatus;

import java.time.Instant;
import java.util.UUID;

public record ApplicationResponse(
        UUID id,
        UUID tenantId,
        UUID candidateId,
        UUID jobId,
        UUID createdByMembershipId,
        ApplicationStatus status,
        Instant appliedAt,
        Instant updatedAt
) {

    public static ApplicationResponse from(
            Application application,
            UUID tenantId
    ) {
        return new ApplicationResponse(
                application.getId(),
                tenantId,
                application.getCandidateId(),
                application.getJobId(),
                application.getCreatedByMembershipId(),
                application.getStatus(),
                application.getAppliedAt(),
                application.getUpdatedAt()
        );
    }
}
