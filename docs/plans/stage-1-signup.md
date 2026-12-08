# Stage 1 plan: app on port 28852 with `POST /api/auth/signup`

**Status:** proposed · **Constitution:** v1.1.0 · **Estimate:** about 35 minutes

## Goal

Run the Spring Boot application on port 28852 and expose one endpoint,
`POST /api/auth/signup`, that validates the request and returns the user
without the password.

### Contract

Request:

```json
{
  "name": "<String, not empty>",
  "lastname": "<String, not empty>",
  "email": "<String, not empty, ends with @acme.com>",
  "password": "<String, not empty>"
}
```

Success: `200 OK`

```json
{
  "name": "<String>",
  "lastname": "<String>",
  "email": "<String>"
}
```

Failure: `400 Bad Request` with Spring's default error body
(`timestamp`, `status`, `error`, `path`).

### Planned endpoints (later stages)

| Group | Endpoint |
|---|---|
| Authentication | `POST /api/auth/signup`, `POST /api/auth/changepass` |
| Business | `GET /api/empl/payment`, `POST /api/acct/payments`, `PUT /api/acct/payments` |
| Service | `PUT /api/admin/user/role`, `DELETE /api/admin/user`, `GET /api/admin/user` |

## Steps

Each step is small and ends with a check, so the build stays green after every
step.

### 1. Port and validation dependency (about 3 minutes)

- Add `server.port=28852` to `src/main/resources/application.properties`.
- Add `spring-boot-starter-validation` to `build.gradle.kts`. Reason: Bean
  Validation for the signup request.
- Check: `./gradlew build` passes and `contextLoads` stays green.

### 2. Request and response classes (about 5 minutes)

- `SignupRequest`: `name`, `lastname`, `email`, `password`, all nullable
  `String?` with `@field:NotBlank`. They are nullable so a missing field still
  reaches validation and returns 400 instead of failing in JSON parsing.
- `email` also matches `^[^@\s]+@acme\.com$`, case-insensitive (constitution
  principle IV).
- `UserResponse`: `name`, `lastname`, `email`. No password field.
- Check: project compiles.

### 3. Signup controller (about 5 minutes)

- `AuthController` with `POST /api/auth/signup`, taking
  `@Valid @RequestBody SignupRequest`, returning `200 OK` with `UserResponse`.
- No persistence in this stage (constitution principle VIII: build only what
  the current stage needs).
- Check: project compiles.

### 4. Security configuration (about 7 minutes)

- Spring Security is already on the classpath, so without this step signup
  returns `401`.
- `SecurityFilterChain`:
  - permit `POST /api/auth/signup` and `/error`;
  - require authentication for every other request (deny by default);
  - disable CSRF for this stateless API.
- `/error` must be permitted, or a validation failure is answered with `401`
  instead of the expected `400` body.
- Check: project compiles and `contextLoads` passes.

### 5. Integration tests with MockMvc (about 10 minutes)

- Before writing them, confirm the Spring Boot 4.1.3 package names for the
  MockMvc test annotations in the Gradle cache (they moved in Boot 4).
- Cases:
  - valid request returns `200` and the body has no `password`;
  - missing `name` returns `400`;
  - blank field returns `400`;
  - `@google.com` email returns `400`;
  - unknown endpoint without credentials returns `401` (deny by default).
- Check: `./gradlew test` passes.

### 6. Run and verify by hand (about 5 minutes)

- `./gradlew bootRun`.
- `curl` the three example requests from the task.
- Confirm the `400` body contains `timestamp`, `status`, `error`, `path`.

## Known gap

Constitution principle VI says every error body includes `message`. The task's
examples show no `message`. This stage keeps Spring's default error body to
match the task; aligning the two is a later decision.

## Done when

- The application starts on port 28852.
- All tests in step 5 pass.
- The three task examples return the expected status and body.
