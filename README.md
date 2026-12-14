# ERP ServiceDesk

Enterprise IT ticket management application built with Spring Boot 3, Thymeleaf, Spring Security, Spring Data JPA, Flyway and PostgreSQL.

## Local development

The default configuration uses the existing file-based H2 database and local attachment storage.

```powershell
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080`.

To seed an administrator, set environment variables before startup:

```powershell
$env:ADMIN_EMAIL="admin@example.com"
$env:ADMIN_PASSWORD="change-this-to-a-unique-secret"
.\mvnw.cmd spring-boot:run
```

`AdminSeedConfig` creates one `ADMIN` account only when the email is not already present, and stores the password as a BCrypt hash. If both variables are absent, seeding is skipped; configuring only one is a startup error. Existing accounts are not overwritten, and there is no public Admin registration route.

`.env.example` lists supported variables but is not loaded automatically by Spring Boot. Configure values in your shell or IDE; never commit populated secrets.

## Database migrations

Flyway migrations are in `src/main/resources/db/migration`. New databases are built by versioned SQL migrations and Hibernate validates the result (`ddl-auto=validate`); it does not update schemas.

The existing H2 file database is preserved. Because it predates Flyway, the first migration run baselines it at version `0`; idempotent initial DDL creates missing tables and indexes without dropping data. Back up `data/servicedesk.mv.db` and the configured local uploads directory before the first run. Existing absolute attachment paths continue to work when their files remain under the same configured local storage root. If startup reports schema validation errors, retain the backup and resolve the schema mismatch before proceeding.

For PostgreSQL, set `SPRING_PROFILES_ACTIVE=prod` and `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`. The production profile selects the PostgreSQL driver and validates the migrated schema.

H2 and PostgreSQL are separate databases; deploying to PostgreSQL does not copy local records automatically. For a data-preserving move, keep the H2 database and uploads untouched as rollback copies, create the PostgreSQL schema with Flyway first, then migrate records in foreign-key order while preserving UUIDs and verify row counts and relationships before switching traffic. Upload each existing local attachment to the private object store, verify it can be downloaded, and only then update its `ticket_attachments.storage_path` to the new object key. Do not start the S3 profile against legacy local paths: the S3 adapter expects object keys. This repository does not run that one-time data transfer automatically.

## Attachment storage

Local development defaults to `APP_STORAGE_PROVIDER=local` and `APP_STORAGE_LOCAL_PATH=./uploads`. Production is configured to use the S3-compatible storage adapter (`APP_STORAGE_PROVIDER=s3`) and the AWS SDK credential chain.

Configure:

- `APP_S3_BUCKET`: existing private bucket name.
- `APP_S3_REGION`: bucket region.
- `APP_S3_ENDPOINT`: optional custom endpoint for an S3-compatible provider.
- `APP_S3_SERVER_SIDE_ENCRYPTION`: defaults to `AES256`; set blank only if the provider applies default server-side encryption itself.
- `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY`: storage credentials from your provider.

Only opaque object keys are stored for new uploads. Downloads are proxied through the app and authorization is checked against the ticket owner. Use a private bucket and least-privilege credentials. For providers that do not support the adapter's SSE-S3 header, configure provider-side default encryption and set `APP_S3_SERVER_SIDE_ENCRYPTION` to an empty value.

## Render deployment

The included `render.yaml` Blueprint defines a Docker-based Java 21 web service, PostgreSQL database, health check, and environment variables. Render builds the included multi-stage `Dockerfile`.

1. Create a new Render Blueprint from the repository.
2. Provide `ADMIN_EMAIL` and `ADMIN_PASSWORD` as secrets.
3. Configure `SPRING_DATASOURCE_URL` using the linked database's internal hostname and port, for example `jdbc:postgresql://HOST:PORT/erp_servicedesk`; Render populates database username/password from the linked database.
4. Configure the private S3-compatible bucket credentials: `APP_S3_BUCKET`, `APP_S3_REGION`, optional `APP_S3_ENDPOINT`, `AWS_ACCESS_KEY_ID`, and `AWS_SECRET_ACCESS_KEY`.
5. Deploy and verify `/actuator/health`.

The container build command is:

```text
mvn -B clean package -DskipTests
```

The container start command is:

```text
java -Dserver.port=${PORT:-8080} -jar /app/app.war
```

For manual deployment without the Blueprint, configure Render's Docker environment to use `Dockerfile`, create a PostgreSQL database, and enter the production environment values listed above. For local Maven builds, use `.\mvnw.cmd clean package` from PowerShell.

The local filesystem is ephemeral on Render and is deliberately not selected in the production profile.
