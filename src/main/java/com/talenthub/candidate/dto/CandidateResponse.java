
package com.talenthub.candidate.dto;

import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CandidateResponse(

        UUID id,
        UUID tenantId,
        UUID assignedRecruiterId,
        UUID createdByMembershipId,
        String firstName,
        String lastName,
        String email,
        String phone,
        String currentTitle,
        String currentCompany,
        String location,
        BigDecimal yearsExperience,
        String summary,
        String source,
        CandidateStatus status,
        Instant createdAt,
        Instant updatedAt

) {

    public static CandidateResponse from(Candidate candidate) {

        return new CandidateResponse(
                candidate.getId(),
                candidate.getTenant().getId(),
                candidate.getAssignedRecruiterId(),
                candidate.getCreatedByMembershipId(),
                candidate.getFirstName(),
                candidate.getLastName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getCurrentTitle(),
                candidate.getCurrentCompany(),
                candidate.getLocation(),
                candidate.getYearsExperience(),
                candidate.getSummary(),
                candidate.getSource(),
                candidate.getStatus(),
                candidate.getCreatedAt(),
                candidate.getUpdatedAt()
        );
    }
}
