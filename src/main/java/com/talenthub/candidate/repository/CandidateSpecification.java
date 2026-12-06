
package com.talenthub.candidate.repository;

import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class CandidateSpecification {

    private CandidateSpecification() {
    }

    public static Specification<Candidate> filterCandidates(
            UUID tenantId,
            String keyword,
            String company,
            String location,
            BigDecimal minExperience,
            BigDecimal maxExperience,
            CandidateStatus status,
            UUID assignedRecruiterId
    ) {

        Objects.requireNonNull(tenantId, "Tenant ID is required");

        if (minExperience != null && minExperience.signum() < 0) {
            throw new IllegalArgumentException(
                    "Minimum experience cannot be negative"
            );
        }

        if (maxExperience != null && maxExperience.signum() < 0) {
            throw new IllegalArgumentException(
                    "Maximum experience cannot be negative"
            );
        }

        if (minExperience != null
                && maxExperience != null
                && minExperience.compareTo(maxExperience) > 0) {
            throw new IllegalArgumentException(
                    "Minimum experience cannot exceed maximum experience"
            );
        }

        return (root, query, criteriaBuilder) -> {

            List<jakarta.persistence.criteria.Predicate> predicates =
                    new ArrayList<>();

            // Mandatory tenant isolation.
            predicates.add(
                    criteriaBuilder.equal(
                            root.get("tenant").get("id"),
                            tenantId
                    )
            );

            // Keyword search.
            if (keyword != null && !keyword.isBlank()) {

                String searchTerm = "%"
                        + keyword.trim().toLowerCase(Locale.ROOT)
                        + "%";

                predicates.add(
                        criteriaBuilder.or(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.get("firstName")),
                                        searchTerm
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.get("lastName")),
                                        searchTerm
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.get("email")),
                                        searchTerm
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.get("currentTitle")),
                                        searchTerm
                                )
                        )
                );
            }

            // Current company.
            if (company != null && !company.isBlank()) {
                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("currentCompany")),
                                "%" + company.trim().toLowerCase(Locale.ROOT) + "%"
                        )
                );
            }

            // Location.
            if (location != null && !location.isBlank()) {
                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("location")),
                                "%" + location.trim().toLowerCase(Locale.ROOT) + "%"
                        )
                );
            }

            // Minimum experience.
            if (minExperience != null) {
                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("yearsExperience"),
                                minExperience
                        )
                );
            }

            // Maximum experience.
            if (maxExperience != null) {
                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("yearsExperience"),
                                maxExperience
                        )
                );
            }

            // Candidate status.
            if (status != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("status"),
                                status
                        )
                );
            }

            // Assigned recruiter.
            if (assignedRecruiterId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("assignedRecruiterId"),
                                assignedRecruiterId
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(
                            new jakarta.persistence.criteria.Predicate[0]
                    )
            );
        };
    }
}
