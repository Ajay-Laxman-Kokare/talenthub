
package com.talenthub.job.dto;

import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record JobResponse(
        UUID id,
        UUID tenantId,
        UUID recruiterId,
        UUID createdByMembershipId,
        String title,
        String description,
        String employmentType,
        String workplaceType,
        String location,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String salaryCurrency,
        Integer openings,
        JobStatus status,
        Instant publishedAt,
        LocalDate closingDate,
        Instant createdAt,
        Instant updatedAt
) {

    public static JobResponse from(Job job, UUID tenantId) {
        return new JobResponse(
                job.getId(),
                tenantId,
                job.getRecruiterId(),
                job.getCreatedByMembershipId(),
                job.getTitle(),
                job.getDescription(),
                job.getEmploymentType(),
                job.getWorkplaceType(),
                job.getLocation(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getSalaryCurrency(),
                job.getOpenings(),
                job.getStatus(),
                job.getPublishedAt(),
                job.getClosingDate(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}
