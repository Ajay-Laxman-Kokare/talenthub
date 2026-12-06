package com.talenthub.recruiter.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.recruiter.dto.RecruiterCreateRequest;
import com.talenthub.recruiter.dto.RecruiterUpdateRequest;
import com.talenthub.recruiter.entity.Recruiter;
import com.talenthub.recruiter.repository.RecruiterRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RecruiterService {

    private final RecruiterRepository recruiterRepository;
    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final AuthorizationService authorizationService;

    public RecruiterService(
            RecruiterRepository recruiterRepository,
            TenantRepository tenantRepository,
            TenantMembershipRepository membershipRepository,
            AuthorizationService authorizationService
    ) {
        this.recruiterRepository = recruiterRepository;
        this.tenantRepository = tenantRepository;
        this.membershipRepository = membershipRepository;
        this.authorizationService = authorizationService;
    }

    @Transactional
    public Recruiter createRecruiter(RecruiterCreateRequest request) {
        Objects.requireNonNull(request, "Recruiter request is required");

        authorizationService.requireRecruiterOrTenantAdmin();

        Actor actor = requireActiveActor();

        if (recruiterRepository.findByTenant_IdAndMembership_Id(
                actor.tenantId(), actor.membershipId()
        ).isPresent()) {
            throw new DuplicateResourceException(
                    "A recruiter profile already exists for this membership"
            );
        }

        Recruiter recruiter = new Recruiter(
                actor.tenant(),
                actor.membership(),
                request.jobTitle(),
                request.phone()
        );

        return recruiterRepository.save(recruiter);
    }

    public Recruiter getRecruiter(UUID recruiterId) {
        Objects.requireNonNull(recruiterId, "Recruiter ID is required");

        Actor actor = requireActiveActor();

        return recruiterRepository.findByIdAndTenant_Id(
                        recruiterId, actor.tenantId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Recruiter not found"));
    }

    public Recruiter getMyRecruiterProfile() {
        Actor actor = requireActiveActor();

        return recruiterRepository.findByTenant_IdAndMembership_Id(
                        actor.tenantId(), actor.membershipId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Recruiter profile not found"));
    }

    public List<Recruiter> getAllRecruiters() {
        Actor actor = requireActiveActor();
        return recruiterRepository.findAllByTenant_Id(actor.tenantId());
    }

    @Transactional
    public Recruiter updateRecruiter(
            UUID recruiterId,
            RecruiterUpdateRequest request
    ) {
        Objects.requireNonNull(recruiterId, "Recruiter ID is required");
        Objects.requireNonNull(request, "Recruiter update request is required");

        Actor actor = requireActiveActor();

        Recruiter recruiter = recruiterRepository.findByIdAndTenant_Id(
                        recruiterId, actor.tenantId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Recruiter not found"));

        authorizationService.requireRecruiterProfileAccess(
                recruiter.getMembership().getId()
        );

        String jobTitle = request.jobTitle() != null
                ? request.jobTitle()
                : recruiter.getJobTitle();

        String phone = request.phone() != null
                ? request.phone()
                : recruiter.getPhone();

        recruiter.updateProfile(jobTitle, phone);

        return recruiterRepository.save(recruiter);
    }

    public boolean recruiterExists(UUID recruiterId) {
        Objects.requireNonNull(recruiterId, "Recruiter ID is required");

        Actor actor = requireActiveActor();
        return recruiterRepository.existsByIdAndTenant_Id(
                recruiterId, actor.tenantId()
        );
    }

    public long countRecruiters() {
        Actor actor = requireActiveActor();
        return recruiterRepository.countByTenant_Id(actor.tenantId());
    }

    private Actor requireActiveActor() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException("Tenant is not active");
        }

        TenantMembership membership =
                membershipRepository.findByIdAndTenant_Id(membershipId, tenantId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Membership not found"));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "An active tenant membership is required"
            );
        }

        if (membership.getUser() == null
                || !userId.equals(membership.getUser().getId())) {
            throw new BusinessRuleViolationException(
                    "Membership does not belong to the authenticated user"
            );
        }

        if (membership.getTenant() == null
                || !tenantId.equals(membership.getTenant().getId())) {
            throw new BusinessRuleViolationException(
                    "Membership does not belong to the requested tenant"
            );
        }

        return new Actor(tenant, membership, tenantId, membershipId);
    }

    private record Actor(
            Tenant tenant,
            TenantMembership membership,
            UUID tenantId,
            UUID membershipId
    ) {
    }
}
