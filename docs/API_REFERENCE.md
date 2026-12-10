# TalentHub API Reference

## 1. Overview

TalentHub is a multi-tenant recruitment management platform built using Java 21, Spring Boot, Spring Security, Spring Data JPA and PostgreSQL.

The REST API supports:
- Authentication and authorization
- Tenant and user management
- Recruiter management
- Candidate management
- Job management
- Application management
- Tenant-isolated recruitment workflows

## 2. Base URL

Local development:

```text
http://localhost:8080
```

API prefix:

```text
/api/v1
```

Protected endpoints require a JWT access token.

```http
Authorization: Bearer <access-token>
```

## 3. Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/auth/login` | Authenticate a user |
| GET | `/api/v1/auth/me` | Get the authenticated user's details |
| POST | `/api/v1/platform/bootstrap` | Initial platform bootstrap |

### Login request

```json
{
  "email": "user@example.com",
  "password": "your-password",
  "tenantSlug": "your-tenant"
}
```

### Login response

The login response contains:

- `accessToken`
- `tokenType`
- `expiresAt`
- `userId`
- `tenantId`
- `membershipId`
- `email`
- `firstName`
- `lastName`
- `tenantName`
- `roles`

Use the returned access token for subsequent authenticated requests.

**Security note:** Platform bootstrap is intended only for initial provisioning. Do not repeatedly call it after the platform has been initialized.

## 4. Candidate Management

Base endpoint:

```text
/api/v1/candidates
```

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/candidates` | Create a candidate |
| GET | `/api/v1/candidates` | List candidates |
| GET | `/api/v1/candidates/{candidateId}` | Get candidate details |
| PATCH | `/api/v1/candidates/{candidateId}` | Update candidate |
| GET | `/api/v1/candidates/search?keyword=` | Search candidates |
| GET | `/api/v1/candidates/status/{status}` | Filter by status |
| GET | `/api/v1/candidates/count` | Count candidates |
| GET | `/api/v1/candidates/count/status/{status}` | Count by status |
| PATCH | `/api/v1/candidates/{id}/archive` | Archive candidate |
| PATCH | `/api/v1/candidates/{id}/reactivate` | Reactivate candidate |
| GET | `/api/v1/candidates/filter` | Multi-criteria filtering |

### Candidate creation request

```json
{
  "firstName": "Rahul",
  "lastName": "Sharma",
  "email": "rahul@example.com",
  "phone": "+919876543210",
  "currentTitle": "Java Developer",
  "currentCompany": "ABC Technologies",
  "location": "Pune",
  "yearsExperience": 6.5,
  "summary": "Experienced Java backend developer",
  "source": "LINKEDIN"
}
```

The `assignedRecruiterId` field is optional.

### Candidate filtering

The filter endpoint supports the following query parameters:

| Parameter | Description |
|---|---|
| `keyword` | Search candidate information |
| `company` | Filter by current company |
| `location` | Filter by location |
| `minExperience` | Minimum experience |
| `maxExperience` | Maximum experience |
| `status` | Candidate status |
| `assignedRecruiterId` | Assigned recruiter |

Example:

```http
GET /api/v1/candidates/filter?location=Pune&minExperience=3&maxExperience=8
```

Invalid filter combinations, such as a minimum experience greater than the maximum, should be rejected by validation.

### Candidate response fields

- `id`
- `tenantId`
- `assignedRecruiterId`
- `createdByMembershipId`
- `firstName`
- `lastName`
- `email`
- `phone`
- `currentTitle`
- `currentCompany`
- `location`
- `yearsExperience`
- `summary`
- `source`
- `status`
- `createdAt`
- `updatedAt`

## 5. Recruiter Management

Base endpoint:

```text
/api/v1/recruiters
```

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/recruiters` | Create recruiter profile |
| GET | `/api/v1/recruiters` | List recruiters |
| GET | `/api/v1/recruiters/me` | Get current user's recruiter profile |
| GET | `/api/v1/recruiters/count` | Count recruiters |
| GET | `/api/v1/recruiters/{recruiterId}` | Get recruiter details |
| PATCH | `/api/v1/recruiters/{recruiterId}` | Update recruiter profile |

### Recruiter creation request

```json
{
  "jobTitle": "Senior Recruiter",
  "phone": "+919876543210"
}
```

### Recruiter response fields

- `id`
- `tenantId`
- `membershipId`
- `jobTitle`
- `phone`
- `createdAt`
- `updatedAt`

A user must have an appropriate role and an associated recruiter profile to use recruiter-specific functionality.

## 6. Job Management

Base endpoint:

```text
/api/v1/jobs
```

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/jobs` | Create job |
| GET | `/api/v1/jobs` | List jobs |
| GET | `/api/v1/jobs/{jobId}` | Get job details |
| PATCH | `/api/v1/jobs/{jobId}` | Update job |
| GET | `/api/v1/jobs/status/{status}` | Filter by status |
| GET | `/api/v1/jobs/search?keyword=` | Search jobs |
| GET | `/api/v1/jobs/count` | Count jobs |
| GET | `/api/v1/jobs/count/status/{status}` | Count by status |
| PATCH | `/api/v1/jobs/{jobId}/publish` | Publish job |
| PATCH | `/api/v1/jobs/{jobId}/hold` | Put job on hold |
| PATCH | `/api/v1/jobs/{jobId}/close` | Close job |
| PATCH | `/api/v1/jobs/{jobId}/cancel` | Cancel job |

### Job creation request

```json
{
  "title": "Senior Java Developer",
  "description": "Looking for an experienced Java developer.",
  "employmentType": "FULL_TIME",
  "workplaceType": "HYBRID",
  "location": "Pune",
  "salaryMin": 1000000,
  "salaryMax": 1600000,
  "salaryCurrency": "INR",
  "openings": 2,
  "closingDate": "2027-01-31"
}
```

The `recruiterId` field is optional.

### Supported employment types

- `FULL_TIME`
- `PART_TIME`
- `CONTRACT`
- `INTERNSHIP`
- `TEMPORARY`

### Supported workplace types

- `ONSITE`
- `REMOTE`
- `HYBRID`

### Job response fields

- `id`
- `tenantId`
- `recruiterId`
- `createdByMembershipId`
- `title`
- `description`
- `employmentType`
- `workplaceType`
- `location`
- `salaryMin`
- `salaryMax`
- `salaryCurrency`
- `openings`
- `status`
- `publishedAt`
- `closingDate`
- `createdAt`
- `updatedAt`

## 7. Application Management

Base endpoint:

```text
/api/v1/applications
```

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/applications` | Create application |
| GET | `/api/v1/applications` | List applications |
| GET | `/api/v1/applications/{applicationId}` | Get application |
| PATCH | `/api/v1/applications/{applicationId}/status` | Update application status |
| GET | `/api/v1/applications/status/{status}` | Filter by status |
| GET | `/api/v1/applications/job/{jobId}` | List applications for a job |
| GET | `/api/v1/applications/candidate/{candidateId}` | List applications for a candidate |
| GET | `/api/v1/applications/exists` | Check candidate-job application |
| GET | `/api/v1/applications/count/status/{status}` | Count by status |
| GET | `/api/v1/applications/count/job/{jobId}` | Count applications for a job |

### Create application request

```json
{
  "candidateId": "candidate-uuid",
  "jobId": "job-uuid"
}
```

Replace the example values with actual candidate and job UUIDs returned by the API.

### Update application status request

```json
{
  "status": "SCREENING"
}
```

### Supported application statuses

```text
APPLIED
SCREENING
SHORTLISTED
INTERVIEW
OFFERED
HIRED
REJECTED
WITHDRAWN
```

The normal forward workflow is:

```text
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
```

`REJECTED` and `WITHDRAWN` are terminal outcomes. `HIRED` is also terminal.

### Application response fields

- `id`
- `tenantId`
- `candidateId`
- `jobId`
- `createdByMembershipId`
- `status`
- `appliedAt`
- `updatedAt`

## 8. Tenant and Identity Management

The platform includes tenant, user, membership and role management.

The exact routes and request schemas for these modules should be taken from the generated OpenAPI specification and the corresponding controllers. Do not assume that a route listed in an older draft is implemented.

Core concepts:

- A tenant represents an isolated customer organization.
- A user represents an identity.
- A tenant membership connects a user to a tenant.
- Roles determine permissions within a tenant.
- A user may have memberships in different tenants.

## 9. Pagination and Sorting

Paginated endpoints use Spring Data pagination where configured.

Common parameters include:

```text
page
size
sort
```

Example:

```http
GET /api/v1/applications?page=0&size=20&sort=appliedAt,desc
```

The default application listing is configured for page size 20 and descending `appliedAt` order.

## 10. Error Handling

The API uses structured error responses.

Example:

```json
{
  "timestamp": "2026-12-07T03:52:57.904227Z",
  "status": 404,
  "error": "Not Found",
  "code": "RESOURCE_NOT_FOUND",
  "message": "Resource not found",
  "path": "/api/v1/example",
  "validationErrors": {}
}
```

The exact message and validation details depend on the error.

Common HTTP status codes:

| Status | Meaning |
|---|---|
| 200 | Request successful |
| 201 | Resource created |
| 400 | Bad request |
| 401 | Authentication required or invalid |
| 403 | Access denied |
| 404 | Resource not found |
| 409 | Conflict |
| 422 | Business rule or validation failure |
| 500 | Unexpected server error |

## 11. Security and Multi-Tenancy

TalentHub uses JWT-based authentication and tenant-scoped authorization.

Important security rules:

1. Protected endpoints require a valid access token.
2. Tenant context is derived from the authenticated identity and validated against persisted membership data.
3. Client-supplied tenant IDs must not be trusted as authorization context.
4. Repository and service operations must enforce tenant boundaries.
5. Role authorities are refreshed from persisted membership roles.
6. Passwords are stored using BCrypt hashing.
7. Cross-tenant access must be rejected.

## 12. API Documentation

When the application is running, the OpenAPI specification and Swagger UI are exposed through:

```text
OpenAPI JSON:
http://localhost:8080/v3/api-docs

Swagger UI:
http://localhost:8080/swagger-ui/index.html
```

Use the generated OpenAPI specification as the final authority for the live controller contracts.

## 13. Important Scope Notes

- Candidate archive/reactivate endpoints are documented; permanent candidate deletion is not claimed here.
- Redis, Kafka and pgvector are future integration options, not claimed as active parts of the current API.
- AI-based resume parsing and semantic matching are future-phase capabilities.
- This document describes the known implemented API contracts. Confirm the final route list and schemas against the running application's OpenAPI output before external publication.
