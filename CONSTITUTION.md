# Account Service API — Constitution

**Version:** 1.1.0 · **Ratified:** 2026-12-08 · **Last amended:** 2026-12-08

## Purpose

Companies send payrolls to employees through corporate mail, which is insecure (sensitive data sits in mailboxes, is
forwarded, and is easy to misdirect) and
awkward to use (no history, no single source of truth). Account Service replaces
that channel: payrolls are published to each employee's account on the corporate
website and exposed through a secure REST API.

This document defines the non-negotiable principles for building the service.
Every design, pull request, and review is checked against it. When a decision
conflicts with this constitution, the constitution wins or is amended first.

## Delivery order

Work proceeds in this order. A later stage never weakens an earlier one.

1. **API structure** — resources, endpoints, request/response contracts.
2. **Role model** — roles, permissions, and the endpoint access matrix.
3. **Business logic** — payroll upload, update, retrieval, and validation rules.
4. **Security hardening** — authentication, password policy, brute-force
   protection, auditing, transport security.

Security principles below apply from stage 1; stage 4 completes and verifies
them, it does not introduce them.

## Core principles

### I. Security first

Payroll data is confidential personal and financial data.

- Every endpoint is authenticated unless it is explicitly listed as public (only signup is public). Deny by default.
- Passwords are stored only as BCrypt hashes (strength ≥ 13). Plain-text
  passwords are never logged, returned, or persisted.
- Password policy: minimum 12 characters; rejected if it appears on the
  breached-password list; a new password must differ from the current one.
- Brute-force protection: a user is locked after 5 consecutive failed logins;
  only an administrator can unlock. Administrators cannot be locked.
- Transport is HTTPS only in every non-local environment.
- Error responses never leak stack traces, internal identifiers, SQL, or the
  existence of other users' data.
- Secrets (keystore passwords, DB credentials) come from environment or a
  secret store, never from source control.

### II. Least privilege through an explicit role model

- Roles are split into two groups that a single user can never mix:
    - **Administrative:** `ADMINISTRATOR`
    - **Business:** `USER`, `ACCOUNTANT`, `AUDITOR`
- The first registered user becomes `ADMINISTRATOR`; every later user starts
  as `USER`.
- An administrator cannot remove their own admin role or delete themselves.
- A user always keeps at least one role.
- Access matrix (any change requires a constitution amendment):

| Endpoint group                   | Anonymous | USER | ACCOUNTANT | ADMINISTRATOR | AUDITOR |
|----------------------------------|-----------|------|------------|---------------|---------|
| `POST /api/auth/signup`          | yes       | yes  | yes        | yes           | yes     |
| `POST /api/auth/changepass`      | no        | yes  | yes        | yes           | no      |
| `GET /api/empl/payment`          | no        | yes  | yes        | no            | no      |
| `POST`, `PUT /api/acct/payments` | no        | no   | yes        | no            | no      |
| `/api/admin/**`                  | no        | no   | no         | yes           | no      |
| `GET /api/security/events`       | no        | no   | no         | no            | yes     |

- Authorization is declared centrally (security configuration or method
  annotations), never by ad-hoc checks scattered through business code.

### III. Employees see only their own data

- An employee can read only their own payrolls; the identity comes from the
  authenticated principal, never from a request parameter.
- Accountants upload and correct payrolls but do not gain read access to the
  employee-facing view of other people's data beyond what the upload contract
  requires.

### IV. Correct, validated payroll data

- Each payroll is unique per employee and period (`MM-yyyy`). Duplicate
  uploads are rejected; corrections go through the update endpoint.
- Salary is a non-negative integer amount in cents; no floating-point money.
- Batch uploads are transactional: one invalid record rolls back the whole
  batch.
- All input is validated at the API boundary (Bean Validation) and rejected
  with `400 Bad Request` and a clear message.
- Emails are case-insensitive and must belong to the corporate domain (configurable, default `@acme.com`).

### V. Auditability

- Security-relevant actions are recorded as security events: user created,
  password changed, role granted/removed, user locked/unlocked, user deleted,
  login failed, access denied, brute force detected.
- Each event stores timestamp, action, subject, object, and request path.
- Events are append-only; no endpoint can edit or delete them.

### VI. Clear, stable API contracts

- RESTful resources, JSON only, consistent field naming.
- Correct status codes: `200`/`201` success, `400` validation, `401`
  unauthenticated, `403` forbidden, `404` not found, `409` conflict where it
  applies.
- One error body shape for every error: `timestamp`, `status`, `error`,
  `message`, `path`.
- Breaking contract changes require a new API version.

### VII. Test-backed changes

- Every endpoint has integration tests covering the success path, validation
  failures, and every role that must be denied.
- Every security rule in this document has at least one test that would fail
  if the rule were removed.
- Bugs are fixed test-first: a failing test reproduces the bug before the fix.
- Tests are never skipped or deleted to make a build pass.

### VIII. Simplicity

- Build what the current stage needs; no speculative features.
- Prefer Spring and Kotlin idioms over custom frameworks.
- Keep layers clear: controller (HTTP), service (business rules), repository (persistence). Controllers contain no
  business logic.

## Technology constraints

Source of truth: `settings.gradle.kts` and `build.gradle.kts`. If they change,
this section is amended to match.

- **Project:** root project `account`, group `org.example`, base package
  `org.example.account`.
- **Language:** Kotlin 2.3.21 (`kotlin("jvm")`, `kotlin("plugin.spring")`),
  compiled with `-Xjsr305=strict` and
  `-Xannotation-default-target=param-property`.
- **JVM:** Java toolchain 23.
- **Framework:** Spring Boot 4.1.3 with Spring Dependency Management 1.1.7.
  - `spring-boot-starter-webmvc` (REST API)
  - `spring-boot-starter-security` (authentication and authorization)
  - Jackson 3 Kotlin module (`tools.jackson.module:jackson-module-kotlin`),
    `kotlin-reflect`
- **Build:** Gradle 9.9.3 wrapper, Kotlin DSL, dependencies from Maven Central.
- **Testing:** JUnit 5 via `kotlin-test-junit5` on the JUnit Platform,
  `spring-boot-starter-webmvc-test` (MockMvc), and
  `spring-boot-starter-security-test`.
- **Planned, not yet declared:** persistence (Spring Data JPA with H2 for
  local development and tests) and `spring-boot-starter-validation` for Bean
  Validation. Each is added in the stage that first needs it. Schema changes
  become versioned migrations once a persistent database is introduced.
- New runtime dependencies need a stated reason in the pull request.

## Quality gates

A change merges only when:

1. The build and full test suite pass.
2. No new compiler warnings, suppressions, or disabled security checks.
3. The access matrix and the tests that enforce it agree.
4. A reviewer has checked the change against this constitution.

## Governance

- This constitution overrides other conventions in the project.
- Amendments are made by pull request that states the change, the reason, and
  the migration impact, and bumps the version:
    - **MAJOR** — a principle is removed or redefined incompatibly.
    - **MINOR** — a principle or section is added or materially expanded.
    - **PATCH** — wording or clarification with no change in meaning.
- Update **Last amended** on every amendment.
