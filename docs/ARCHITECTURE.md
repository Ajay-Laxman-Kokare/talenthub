# TalentHub — System Architecture

## 1. Overview

TalentHub is a multi-tenant recruitment management platform built using Java 21, Spring Boot and PostgreSQL.

It manages:
- Candidates
- Recruiters
- Job openings
- Job applications
- Users, memberships and roles
- Tenant-level data isolation

The application follows a modular monolith architecture.

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot |
| API | Spring Web MVC |
| Security | Spring Security |
| Authentication | JWT / OAuth2 Resource Server |
| Password hashing | BCrypt |
| ORM | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Migrations | Flyway |
| Validation | Jakarta Bean Validation |
| Testing | JUnit 5 / Mockito |
| Logging | SLF4J / Logback |
| Build | Maven |
| API documentation | Springdoc OpenAPI |

Redis, Kafka and pgvector are potential future integrations, not active dependencies of the current core implementation.

## 3. High-Level Architecture

Client
  |
  v
REST Controllers
  |
  v
Spring Security and JWT validation
  |
  v
Tenant Context Filter
  |
  v
Service Layer
  |
  v
Repository Layer
  |
  v
Spring Data JPA / Hibernate
  |
  v
PostgreSQL

### Architectural layers

- Controller: handles HTTP requests and responses.
- Security: authenticates users and establishes authorization context.
- Service: implements business rules and access checks.
- Repository: performs database operations.
- Entity: represents persisted domain objects.
- DTO: controls API request and response structures.

## 4. Modular Monolith

The application separates business capabilities into modules:

| Module | Responsibility |
|---|---|
| Candidate | Candidate profiles, search and filtering |
| Recruiter | Recruiter profiles |
| Job | Job creation and lifecycle |
| Application | Candidate-job applications and status |
| Identity | Users, memberships, roles and authentication |
| Tenant | Tenant management and tenant context |
| Config | Application and security configuration |
| Exception | Centralized exception handling |

Each module owns its domain logic. The application remains a single deployable unit.

This avoids premature microservice complexity while keeping the codebase organized for future evolution.

## 5. Multi-Tenant Architecture

TalentHub uses a shared PostgreSQL database and shared schema.

Each customer organization is represented by a tenant.

Core identity relationships:

- Tenant represents a customer organization.
- User represents an authenticated identity.
- TenantMembership connects a user to a tenant.
- MembershipRole assigns roles to a membership.
- Roles determine permitted operations.

Domain records contain tenant identifiers.

Tenant isolation is enforced through:
- Authenticated tenant context.
- Tenant-scoped service and repository operations.
- Membership validation.
- Tenant-aware composite foreign keys.
- Database constraints on related records.

Client-supplied tenant IDs are not trusted as authorization context.

## 6. Authentication and Authorization

Authentication flow:

1. User submits email, password and tenant slug.
2. Authentication service validates the credentials.
3. The system verifies the user, tenant and active membership.
4. A signed JWT access token is issued.
5. Client sends the token with protected API requests.
6. Spring Security validates the token.
7. TenantContextFilter validates the identity and membership against the database.
8. Current membership roles are loaded.
9. Tenant context is established for request processing.
10. Service-level authorization checks control access.

Security implementation includes:
- JWT authentication.
- RSA signing and verification.
- BCrypt password hashing.
- Database-backed role validation.
- Tenant membership validation.
- Tenant context cleanup after request processing.

## 7. Database Design

Core entities:

| Entity | Purpose |
|---|---|
| Tenant | Customer organization |
| User | User identity |
| TenantMembership | Tenant-user relationship |
| Role | Authorization role |
| MembershipRole | Membership-role assignment |
| Recruiter | Recruiter profile |
| Candidate | Candidate profile |
| Job | Job opening |
| Application | Candidate-job relationship |

Database design uses:
- UUID primary keys.
- Foreign keys.
- Unique constraints.
- Check constraints.
- Tenant-aware composite foreign keys.
- Indexes for commonly queried fields.
- Flyway versioned migrations.

Related records must belong to the same tenant. For example, an application cannot connect a candidate from one tenant to a job belonging to another tenant.

## 8. Recruitment Domain Flow

Candidate creation
       |
       v
Job creation
       |
       v
Job publication
       |
       v
Application creation
       |
       v
APPLIED
       |
       v
SCREENING
       |
       v
SHORTLISTED
       |
       v
INTERVIEW
       |
       v
OFFERED
       |
       v
HIRED

REJECTED and WITHDRAWN are also supported as terminal outcomes.

Business rules validate candidate activity, job availability, tenant consistency and permitted application status transitions.

## 9. Validation and Error Handling

Request DTOs use validation constraints.

Business rules are enforced in service and domain layers.

Centralized exception handling returns structured API errors containing:
- Timestamp
- HTTP status
- Error code
- Message
- Request path
- Validation errors

This provides consistent error responses and prevents invalid domain state.

## 10. Testing Strategy

The testing approach includes:

### Unit testing
- Service business rules.
- Domain behavior.
- Authorization checks.
- Search and filtering specifications.

### Integration testing
- Repository operations.
- PostgreSQL persistence.
- Tenant isolation.
- Database relationships.

### Build verification

Maven verification runs the configured compilation and test lifecycle.

A successful build does not, by itself, prove production readiness or complete end-to-end behavior.

## 11. Scalability Strategy

The modular monolith can scale horizontally by running multiple application instances behind a load balancer.

Potential improvements include:

- Stateless application instances.
- Database connection pool tuning.
- Pagination for large result sets.
- Query and index optimization.
- PostgreSQL read replicas.
- Data archival and partitioning when required.
- Monitoring and performance testing.

Redis could later support selected caching and rate-limiting workloads.

Kafka could later support asynchronous processing, notifications and background jobs.

These integrations require separate implementation and validation.

## 12. Future AI Architecture

AI capabilities are planned as a separate layer so that core recruitment workflows continue working independently.

Potential capabilities:
- Resume parsing.
- Skill extraction.
- Job description analysis.
- Semantic candidate-job matching.
- Recruitment workflow assistance.

Potential technologies:
- LangChain4j.
- LangGraph4j.
- Embedding models.
- PostgreSQL pgvector.

AI-generated results must still pass normal tenant authorization and business validation.

## 13. Production Readiness Considerations

Before production deployment, validate:

- TLS and secure secret management.
- Database backup and recovery.
- Rate limiting.
- Audit logging coverage.
- Monitoring and alerting.
- Load and performance testing.
- Security testing.
- Deployment and rollback procedures.

These are operational validation items, not claims that all have already been implemented.

## 14. Key Architectural Decisions

| Decision | Reason |
|---|---|
| Modular monolith | Maintainability without premature distributed complexity |
| Shared PostgreSQL schema | Efficient multi-tenant data storage |
| UUID identifiers | Stable domain identifiers |
| Tenant-aware constraints | Relational data consistency |
| JWT authentication | Stateless API authentication |
| Database-backed roles | Current authorization state |
| Flyway migrations | Version-controlled schema evolution |
| Separate AI layer | Core workflows remain independent of AI |

## 15. Conclusion

TalentHub provides a modular foundation for multi-tenant recruitment management.

Its architecture separates identity, tenant management and recruitment workflows while enforcing tenant-aware access and database consistency.

The design supports future horizontal scaling, asynchronous processing and AI-assisted recruitment without making those capabilities prerequisites for the core platform.
