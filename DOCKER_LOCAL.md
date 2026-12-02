# Local Docker environment

This Compose stack is for isolated local testing. It creates its own MySQL 8 database named `webkorps_training_docker` and a named volume; it does not connect to or copy data from `webkorps_training`. Flyway runs against this Docker-only database when the backend starts.

## Prerequisites

- Docker Desktop with Docker Compose v2
- Internet access for the initial image and Maven/npm dependency downloads

## Configure and start

From the repository root in PowerShell:

```powershell
Copy-Item .env.example .env
```

Edit `.env` and replace every `CHANGE_ME` value. Set a unique JWT secret with at least 32 bytes and local-only manager/database passwords. `AWS_S3_BUCKET_NAME` must identify the intended bucket for a later authorized AWS test; this setup does not perform S3 writes. For local development, Compose mounts the Windows AWS shared credentials file at `%USERPROFILE%\.aws\credentials` read-only into the backend at `/app/.aws/credentials`. `AWS_SHARED_CREDENTIALS_FILE=/app/.aws/credentials` directs the AWS SDK credential provider to that mounted file. Credentials are not baked into the backend image or stored in `.env`; do not put access keys there.

Then build and start the three services:

```powershell
docker compose up --build -d
docker compose ps
```

The defaults use `http://localhost:5174` for the frontend, `http://localhost:8081` for the backend health endpoint, and host port `3307` for the isolated Docker MySQL. These can be changed in `.env` if those ports are occupied. The frontend proxies `/api/*` to the backend over the Compose network, so its production bundle uses the relative `/api/v1` URL instead of a localhost API address.

The Docker profile requires the environment values listed in `.env.example`; Compose activates it explicitly. It validates the schema with Hibernate and enables the existing Flyway migrations against the isolated database only. A local bootstrap manager is seeded on first startup using the local-only values in `.env`.

## Check status and logs

```powershell
docker compose ps
docker compose logs --tail 100 wtp-backend
Invoke-WebRequest http://localhost:8081/actuator/health
Invoke-WebRequest http://localhost:5174/
```

Open `http://localhost:5174` and sign in with the manager email/password configured in `.env`. Employee login, approval, and application workflows still require appropriate accounts to be created through the application.

To stop only this Compose project while preserving its database volume:

```powershell
docker compose stop
```

Do not run `docker compose down --volumes` if you need to retain local test data. Images and the named volume are intentionally left for the developer to manage.

## AWS and deployment boundary

The backend continues to use AWS SDK v2 `DefaultCredentialsProvider`, region `AWS_REGION`, and bucket `AWS_S3_BUCKET_NAME`. For local development, Compose mounts `%USERPROFILE%\.aws\credentials` read-only at `/app/.aws/credentials`, and `AWS_SHARED_CREDENTIALS_FILE` points the SDK to that path. Compose also passes through `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, and `AWS_SESSION_TOKEN` only when already set in the launching shell. Never put credentials in frontend variables, Dockerfiles, `.env`, the repository, or a built image. This guide does not perform S3 operations or modify AWS.

This guide configures local containers only; it is not an AWS deployment recipe.
