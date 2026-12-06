package com.talenthub.candidate.repository;

import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class CandidateSpecificationTest {

    @Test
    void shouldCreateSpecificationWithTenantId() {
        Specification<Candidate> specification =
                CandidateSpecification.filterCandidates(
                        UUID.randomUUID(),
                        null, null, null,
                        null, null, null, null
                );

        assertNotNull(specification);
    }

    @Test
    void shouldCreateSpecificationWithAllFilters() {
        Specification<Candidate> specification =
                CandidateSpecification.filterCandidates(
                        UUID.randomUUID(),
                        "Rahul",
                        "Google",
                        "Mumbai",
                        BigDecimal.valueOf(3),
                        BigDecimal.valueOf(8),
                        CandidateStatus.ACTIVE,
                        UUID.randomUUID()
                );

        assertNotNull(specification);
    }

    @Test
    void shouldCreateSpecificationWithExperienceOnly() {
        Specification<Candidate> specification =
                CandidateSpecification.filterCandidates(
                        UUID.randomUUID(),
                        null, null, null,
                        BigDecimal.valueOf(5),
                        BigDecimal.valueOf(10),
                        null, null
                );

        assertNotNull(specification);
    }

    @Test
    void shouldCreateSpecificationWithStatusOnly() {
        Specification<Candidate> specification =
                CandidateSpecification.filterCandidates(
                        UUID.randomUUID(),
                        null, null, null,
                        null, null,
                        CandidateStatus.ARCHIVED,
                        null
                );

        assertNotNull(specification);
    }
}