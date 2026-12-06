
package com.talenthub.candidate.service;

import com.talenthub.candidate.dto.CandidateCreateRequest;
import com.talenthub.candidate.dto.CandidateUpdateRequest;
import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;
import com.talenthub.candidate.repository.CandidateRepository;
import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.recruiter.entity.Recruiter;
import com.talenthub.recruiter.repository.RecruiterRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import com.talenthub.candidate.repository.CandidateSpecification;
import java.math.BigDecimal;

@Service
@Transactional(readOnly = true)
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final RecruiterRepository recruiterRepository;
    private final AuthorizationService authorizationService;

    public CandidateService(
            CandidateRepository candidateRepository,
            TenantRepository tenantRepository,
            TenantMembershipRepository membershipRepository,
            RecruiterRepository recruiterRepository,
            AuthorizationService authorizationService
    ) {
        this.candidateRepository = Objects.requireNonNull(candidateRepository);
        this.tenantRepository = Objects.requireNonNull(tenantRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.recruiterRepository = Objects.requireNonNull(recruiterRepository);
        this.authorizationService = Objects.requireNonNull(authorizationService);
    }

    // CREATE CANDIDATE

    @Transactional
    public Candidate createCandidate(CandidateCreateRequest request) {

        Objects.requireNonNull(request, "Candidate request is required");
        authorizationService.requireRecruitmentWritePermission();

        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Candidates cannot be created for an inactive tenant"
            );
        }

        TenantMembership membership = membershipRepository
                .findByIdAndTenant_Id(membershipId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Membership not found"));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "An active membership is required to create candidates"
            );
        }

        if (!membership.getUser().getId().equals(userId)) {
            throw new BusinessRuleViolationException(
                    "Authenticated user does not match tenant membership"
            );
        }

        String email = request.email() == null
                ? null
                : request.email().trim().toLowerCase(Locale.ROOT);

        if (email != null && !email.isBlank()
                && candidateRepository.existsByTenant_IdAndEmailIgnoreCase(
                tenantId, email
        )) {
            throw new DuplicateResourceException(
                    "A candidate with this email already exists in this tenant"
            );
        }

        Candidate candidate = new Candidate(
                tenant,
                membership,
                request.firstName(),
                request.lastName()
        );

        candidate.updateProfile(
                request.firstName(),
                request.lastName(),
                email,
                request.phone(),
                request.currentTitle(),
                request.currentCompany(),
                request.location(),
                request.summary(),
                request.source()
        );

        if (request.yearsExperience() != null) {
            candidate.updateExperience(request.yearsExperience());
        }

        if (request.assignedRecruiterId() != null) {

            Recruiter recruiter = recruiterRepository
                    .findByIdAndTenant_Id(
                            request.assignedRecruiterId(),
                            tenantId
                    )
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Recruiter not found in this tenant"
                            ));

            candidate.assignRecruiter(recruiter);
        }

        return candidateRepository.save(candidate);
    }

    // UPDATE CANDIDATE

    @Transactional
    public Candidate updateCandidate(
            UUID candidateId,
            CandidateUpdateRequest request
    ) {

        Objects.requireNonNull(candidateId, "Candidate ID is required");
        Objects.requireNonNull(request, "Candidate update request is required");
        authorizationService.requireRecruitmentWritePermission();

        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Candidates cannot be updated for an inactive tenant"
            );
        }

        TenantMembership membership = membershipRepository
                .findByIdAndTenant_Id(membershipId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Membership not found"));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || !membership.getUser().getId().equals(userId)) {
            throw new BusinessRuleViolationException(
                    "An active tenant membership is required"
            );
        }

        Candidate candidate = candidateRepository
                .findByIdAndTenant_Id(candidateId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Candidate not found"));

        String email = request.email();

        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);

            if (!email.isBlank()
                    && !email.equalsIgnoreCase(candidate.getEmail())
                    && candidateRepository
                    .existsByTenant_IdAndEmailIgnoreCaseAndIdNot(
                            tenantId,
                            email,
                            candidateId
                    )) {
                throw new DuplicateResourceException(
                        "A candidate with this email already exists in this tenant"
                );
            }
        }

        candidate.updateProfile(
                request.firstName() != null
                        ? request.firstName() : candidate.getFirstName(),

                request.lastName() != null
                        ? request.lastName() : candidate.getLastName(),

                request.email() != null
                        ? email : candidate.getEmail(),

                request.phone() != null
                        ? request.phone() : candidate.getPhone(),

                request.currentTitle() != null
                        ? request.currentTitle() : candidate.getCurrentTitle(),

                request.currentCompany() != null
                        ? request.currentCompany() : candidate.getCurrentCompany(),

                request.location() != null
                        ? request.location() : candidate.getLocation(),

                request.summary() != null
                        ? request.summary() : candidate.getSummary(),

                request.source() != null
                        ? request.source() : candidate.getSource()
        );

        if (request.yearsExperience() != null) {
            candidate.updateExperience(request.yearsExperience());
        }

        if (request.assignedRecruiterId() != null) {

            Recruiter recruiter = recruiterRepository
                    .findByIdAndTenant_Id(
                            request.assignedRecruiterId(),
                            tenantId
                    )
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Recruiter not found in this tenant"
                            ));

            candidate.assignRecruiter(recruiter);
        }

        return candidateRepository.save(candidate);
    }

    // ARCHIVE CANDIDATE

    @Transactional
    public Candidate archiveCandidate(UUID candidateId) {

        Objects.requireNonNull(candidateId, "Candidate ID is required");
        authorizationService.requireRecruitmentWritePermission();

        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Candidates cannot be archived for an inactive tenant"
            );
        }

        TenantMembership membership = membershipRepository
                .findByIdAndTenant_Id(membershipId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Membership not found"));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || !membership.getUser().getId().equals(userId)) {
            throw new BusinessRuleViolationException(
                    "An active tenant membership is required"
            );
        }

        Candidate candidate = candidateRepository
                .findByIdAndTenant_Id(candidateId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Candidate not found"));

        if (candidate.getStatus() == CandidateStatus.ARCHIVED) {
            throw new BusinessRuleViolationException(
                    "Candidate is already archived"
            );
        }

        candidate.archive();

        return candidateRepository.save(candidate);
    }

    // GET CANDIDATE

    public Candidate getCandidate(UUID candidateId, UUID tenantId) {

        validateIdentifiers(candidateId, tenantId);
        validateTenantScope(tenantId);

        return candidateRepository
                .findByIdAndTenant_Id(candidateId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Candidate not found"));
    }

    // GET ALL CANDIDATES

    public Page<Candidate> getAllCandidates(
            UUID tenantId,
            Pageable pageable
    ) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");
        validateTenantScope(tenantId);
        Objects.requireNonNull(pageable, "Pageable is required");

        return candidateRepository.findAllByTenant_Id(tenantId, pageable);
    }

    // FILTER CANDIDATES BY STATUS

    public Page<Candidate> getCandidatesByStatus(
            UUID tenantId,
            CandidateStatus status,
            Pageable pageable
    ) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");
        validateTenantScope(tenantId);
        Objects.requireNonNull(status, "Candidate status is required");
        Objects.requireNonNull(pageable, "Pageable is required");

        return candidateRepository.findAllByTenant_IdAndStatus(
                tenantId,
                status,
                pageable
        );
    }

    // SEARCH CANDIDATES

    public Page<Candidate> searchCandidates(
            UUID tenantId,
            String keyword,
            Pageable pageable
    ) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");
        validateTenantScope(tenantId);
        Objects.requireNonNull(pageable, "Pageable is required");

        if (keyword == null || keyword.isBlank()) {
            throw new BusinessRuleViolationException(
                    "Search keyword must not be empty"
            );
        }

        String normalizedKeyword =
                keyword.trim().toLowerCase(Locale.ROOT);

        return candidateRepository.searchByKeyword(
                tenantId,
                normalizedKeyword,
                pageable
        );
    }

    // COUNT CANDIDATES

    public long countCandidates(UUID tenantId) {

        Objects.requireNonNull(tenantId, "Tenant ID is required");
        validateTenantScope(tenantId);

        return candidateRepository.countByTenant_Id(tenantId);
    }

    // COUNT CANDIDATES BY STATUS

    public long countCandidatesByStatus(
            UUID tenantId,
            CandidateStatus status
    ) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");
        validateTenantScope(tenantId);
        Objects.requireNonNull(status, "Candidate status is required");

        return candidateRepository.countByTenant_IdAndStatus(
                tenantId,
                status
        );
    }

    private void validateIdentifiers(
            UUID candidateId,
            UUID tenantId
    ) {
        Objects.requireNonNull(candidateId, "Candidate ID is required");
        Objects.requireNonNull(tenantId, "Tenant ID is required");
    }

    // REACTIVATE CANDIDATE

    @Transactional
    public Candidate reactivateCandidate(UUID candidateId) {

        Objects.requireNonNull(candidateId, "Candidate ID is required");
        authorizationService.requireRecruitmentWritePermission();

        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Candidates cannot be reactivated for an inactive tenant"
            );
        }

        TenantMembership membership = membershipRepository
                .findByIdAndTenant_Id(membershipId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Membership not found"));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || !membership.getUser().getId().equals(userId)) {
            throw new BusinessRuleViolationException(
                    "An active tenant membership is required"
            );
        }

        Candidate candidate = candidateRepository
                .findByIdAndTenant_Id(candidateId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Candidate not found"));

        if (candidate.getStatus() == CandidateStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Candidate is already active"
            );
        }

        candidate.reactivate();

        return candidateRepository.save(candidate);
    }
    // MULTI-CRITERIA CANDIDATE FILTERING

    public Page<Candidate> filterCandidates(
            UUID tenantId,
            String keyword,
            String company,
            String location,
            BigDecimal minExperience,
            BigDecimal maxExperience,
            CandidateStatus status,
            UUID assignedRecruiterId,
            Pageable pageable
    ) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");
        validateTenantScope(tenantId);
        Objects.requireNonNull(pageable, "Pageable is required");

        if (minExperience != null && minExperience.signum() < 0) {
            throw new BusinessRuleViolationException(
                    "Minimum experience cannot be negative"
            );
        }

        if (maxExperience != null && maxExperience.signum() < 0) {
            throw new BusinessRuleViolationException(
                    "Maximum experience cannot be negative"
            );
        }

        if (minExperience != null && maxExperience != null
                && minExperience.compareTo(maxExperience) > 0) {
            throw new BusinessRuleViolationException(
                    "Minimum experience cannot exceed maximum experience"
            );
        }

        return candidateRepository.findAll(
                CandidateSpecification.filterCandidates(
                        tenantId,
                        keyword,
                        company,
                        location,
                        minExperience,
                        maxExperience,
                        status,
                        assignedRecruiterId
                ),
                pageable
        );
    }
    private void validateTenantScope(UUID tenantId) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");

        if (!TenantContext.requireTenantId().equals(tenantId)) {
            throw new BusinessRuleViolationException(
                    "Requested tenant does not match authenticated tenant"
            );
        }
    }
}
