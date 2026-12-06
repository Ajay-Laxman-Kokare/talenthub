
package com.talenthub.candidate.repository;

import com.talenthub.candidate.entity.Candidate;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CandidateRepositoryIntegrationTest {

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TenantMembershipRepository membershipRepository;

    private Tenant tenantA;
    private Tenant tenantB;

    private Candidate candidateA;
    private Candidate candidateB;

    @BeforeEach
    void setUp() {

        tenantA = tenantRepository.saveAndFlush(
                new Tenant("Company A", "company-a")
        );

        tenantB = tenantRepository.saveAndFlush(
                new Tenant("Company B", "company-b")
        );

        User userA = userRepository.saveAndFlush(
                new User("admin-a@test.com", "Admin", "A")
        );

        User userB = userRepository.saveAndFlush(
                new User("admin-b@test.com", "Admin", "B")
        );

        TenantMembership membershipA =
                new TenantMembership(tenantA, userA);
        membershipA.activate();

        TenantMembership membershipB =
                new TenantMembership(tenantB, userB);
        membershipB.activate();

        membershipA = membershipRepository.saveAndFlush(membershipA);
        membershipB = membershipRepository.saveAndFlush(membershipB);

        candidateA = new Candidate(
                tenantA,
                membershipA,
                "Rahul",
                "Sharma"
        );

        candidateA.updateProfile(
                "Rahul",
                "Sharma",
                null,
                null,
                null,
                "TechCorp",
                null,
                null,
                null
        );

        candidateA = candidateRepository.saveAndFlush(candidateA);

        candidateB = candidateRepository.saveAndFlush(
                new Candidate(tenantB, membershipB, "Priya", "Patel")
        );

        candidateRepository.flush();
    }

    @Test
    void shouldReturnOnlyCandidatesBelongingToRequestedTenant() {

        var specification = CandidateSpecification.filterCandidates(
                tenantA.getId(),
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        var results = candidateRepository.findAll(
                specification,
                PageRequest.of(0, 10)
        );

        assertEquals(1, results.getTotalElements());
        assertEquals(candidateA.getId(), results.getContent().get(0).getId());
        assertNotEquals(candidateB.getId(), results.getContent().get(0).getId());
    }

    @Test
    void shouldNotReturnAnotherTenantsCandidateEvenWhenKeywordMatches() {

        var specification = CandidateSpecification.filterCandidates(
                tenantA.getId(),
                "Priya",
                null,
                null,
                null,
                null,
                null,
                null
        );

        var results = candidateRepository.findAll(
                specification,
                PageRequest.of(0, 10)
        );

        assertEquals(0, results.getTotalElements());
        assertTrue(results.isEmpty());
    }

    @Test
    void shouldReturnOnlyTenantBCandidatesWhenTenantBRequestsThem() {

        var specification = CandidateSpecification.filterCandidates(
                tenantB.getId(),
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        var results = candidateRepository.findAll(
                specification,
                PageRequest.of(0, 10)
        );

        assertEquals(1, results.getTotalElements());
        assertEquals(candidateB.getId(), results.getContent().get(0).getId());
        assertNotEquals(candidateA.getId(), results.getContent().get(0).getId());
    }

    @Test
    void shouldApplyPaginationWithinTenantBoundary() {

        var specification = CandidateSpecification.filterCandidates(
                tenantA.getId(),
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        var results = candidateRepository.findAll(
                specification,
                PageRequest.of(0, 1)
        );

        assertEquals(1, results.getTotalElements());
        assertEquals(1, results.getContent().size());
        assertEquals(
                tenantA.getId(),
                results.getContent().get(0).getTenant().getId()
        );
    }

    @Test
    void shouldApplyKeywordAndCompanyFiltersWithinTenantBoundary() {

        var specification = CandidateSpecification.filterCandidates(
                tenantA.getId(),
                "Rahul",
                "TechCorp",
                null,
                null,
                null,
                null,
                null
        );

        var results = candidateRepository.findAll(
                specification,
                PageRequest.of(0, 10)
        );

        assertEquals(1, results.getTotalElements());
        assertEquals(candidateA.getId(), results.getContent().get(0).getId());
        assertEquals(
                tenantA.getId(),
                results.getContent().get(0).getTenant().getId()
        );
    }
}
