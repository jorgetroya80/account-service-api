# Account Service API

Backend service that publishes payrolls to employee accounts and exposes them through a secure REST API. It replaces corporate mail as the payroll channel: payrolls are stored once, versioned by period, and read over HTTPS with role-based access. Built as a training project for secure API design.

## Features

- Signup and password change, with a password policy (minimum 12 characters, breached-password list, must differ from the current one).
- Payroll upload, correction, and per-employee history by period.
- Role model: `ADMINISTRATOR`, `ACCOUNTANT`, `USER`, `AUDITOR`. The first registered user is the administrator.
- Administrative user management: list, delete, role changes, lock/unlock.
- Brute-force protection: 5 consecutive failed logins lock the account.
- Security events stored in the database and readable by the auditor.
- HTTPS only, with a self-signed certificate for local use.

## Requirements

- JDK 23 (Java toolchain 23).
- Gradle is provided by the wrapper (`./gradlew`); no separate install.
- `keytool` (ships with the JDK) to generate the local certificate.
- `curl` for manual API checks (optional).
- Kotlin 2.3.21, Spring Boot 4.1.3 (Spring Framework 7, Spring Security 7). Resolved by Gradle.

## Setup

1. Choose a keystore password and export it. Use the same value everywhere the app or tests run.

   ```bash
   export SERVER_SSL_KEY_STORE_PASSWORD='<password>'
   ```

2. Generate the local keystore. It is git-ignored and must not be committed.

   ```bash
   mkdir -p src/main/resources/keystore
   keytool -genkeypair -alias accountant_service -keyalg RSA -keysize 2048 \
     -storetype PKCS12 -keystore src/main/resources/keystore/service.p12 \
     -storepass '<password>' -keypass '<password>' -validity 3650 \
     -dname "CN=accountant_service" \
     -ext "SAN=dns:localhost,ip:127.0.0.1"
   ```

3. Export the certificate for clients.

   ```bash
   keytool -exportcert -rfc -alias accountant_service -keystore src/main/resources/keystore/service.p12 -storetype PKCS12 -storepass '<password>' -file ~/accountant_service.pem
   ```

The database is a local H2 file at `../service_db` (outside the project folder). `schema.sql` creates tables on startup.

## Run

```bash
./gradlew bootRun
```

Service listens on `https://localhost:28852`. Plain HTTP is refused.

In an IDE, set `SERVER_SSL_KEY_STORE_PASSWORD` in the run configuration; IDEs do not always inherit shell exports.

## Test

```bash
./gradlew cleanTest test
```

Tests need the keystore and `SERVER_SSL_KEY_STORE_PASSWORD` set. End-to-end tests run against the real server over HTTPS.

## Try it

```bash
curl --cacert ~/accountant_service.pem https://localhost:28852/api/auth/signup -X POST \
  -H 'Content-Type: application/json' \
  -d '{"name":"John","lastname":"Doe","email":"johndoe@acme.com","password":"B3Fagws6zcBa"}'
```

The first signup becomes the administrator.

## API routes

All routes are HTTPS. Protected routes use HTTP Basic authentication. Errors use one body shape: `timestamp`, `status`, `error`, `message`, `path`.

| Method | Path | Roles | Purpose |
|---|---|---|---|
| POST | `/api/auth/signup` | anonymous | Register a user |
| POST | `/api/auth/changepass` | USER, ACCOUNTANT, ADMINISTRATOR | Change own password |
| GET | `/api/empl/payment` | USER, ACCOUNTANT | Own payroll history, or one period with `?period=MM-yyyy` |
| POST | `/api/acct/payments` | ACCOUNTANT | Upload payrolls (batch, transactional) |
| PUT | `/api/acct/payments` | ACCOUNTANT | Correct an uploaded payroll |
| GET | `/api/admin/user` | ADMINISTRATOR | List users with roles |
| DELETE | `/api/admin/user/{email}` | ADMINISTRATOR | Delete a user and their payrolls |
| PUT | `/api/admin/user/role` | ADMINISTRATOR | Grant or remove a role |
| PUT | `/api/admin/user/access` | ADMINISTRATOR | Lock or unlock a user |
| GET | `/api/security/events` | AUDITOR | All security events, ascending by id |

Unknown routes and roles without access return `403` (deny by default). Anonymous requests return `401`.

Security events recorded: `CREATE_USER`, `CHANGE_PASSWORD`, `ACCESS_DENIED`, `LOGIN_FAILED`, `GRANT_ROLE`, `REMOVE_ROLE`, `LOCK_USER`, `UNLOCK_USER`, `DELETE_USER`, `BRUTE_FORCE`.

## Security notes

- The keystore is self-signed and for training only. Real deployments need a certificate from a trusted CA.
- No password is stored in source control. The keystore password comes from `SERVER_SSL_KEY_STORE_PASSWORD`.
- Passwords are stored as BCrypt hashes (strength 13).
- Nothing is recorded for requests without credentials; failed logins with a name are recorded.

## Project structure

```
account-service-api/
├── CONSTITUTION.md              Project principles, access matrix, amendment log
├── README.md                    This file
├── build.gradle.kts             Build and dependencies
├── settings.gradle.kts
├── gradlew, gradlew.bat         Gradle wrapper
├── docs/plans/                  Per-stage plans (stages 1–7)
├── src/main/kotlin/org/example/account/
│   ├── AccountServiceApiApplication.kt
│   ├── config/                  Security, HTTPS, auth entry point, access denied handler
│   ├── controller/              REST endpoints
│   ├── dto/                     Request and response bodies
│   ├── exception/               API errors and the error-body handler
│   ├── repository/              JDBC persistence (users, roles, payrolls, events)
│   └── service/                 Business rules (signup, payroll, roles, lock, events)
├── src/main/resources/
│   ├── application.properties   Port, datasource, SSL settings
│   ├── schema.sql               Tables, seed roles, migrations
│   ├── breached-passwords.txt   Password policy list
│   └── keystore/                Local certificate (git-ignored, not committed)
└── src/test/kotlin/org/example/account/
    ├── config/                  Security, HTTPS, access matrix tests
    ├── controller/              End-to-end API tests
    ├── dto/, exception/         Validation and error tests
    ├── repository/              Persistence and migration tests
    ├── service/                 Business rule tests
    └── support/                 Shared test base and TLS test client
```
