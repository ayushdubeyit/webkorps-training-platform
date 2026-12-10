# Production deployment on AWS EC2

## Architecture

The EC2 host runs Docker Compose with three services on a private Compose bridge network. Nginx is the only service published on the host, on TCP port 80. It serves the React SPA and forwards `/api/` requests to `wtp-backend:8080`. The backend has no host port and connects to MySQL at `mysql:3306`. MySQL has no host port. Docker named volumes persist the MySQL data directory and the backend's configured local training-file directory.

Training PDFs and Project Tools PDFs/videos are stored in the configured private S3 bucket by the AWS SDK. The backend uses the SDK default credential provider chain, which obtains temporary credentials from the EC2 instance profile. No AWS keys or host credential files are passed to containers. S3 is in `ap-south-1`; ECR is in `us-east-1`.

Images default to `756536536458.dkr.ecr.us-east-1.amazonaws.com/wtp-backend:8` and `.../wtp-frontend:8`. Compose requires the same `PROD_IMAGE_TAG` for both; change it when Jenkins publishes a matching pair.

## Environment variables

Copy `.env.example` to a private `.env.prod` file on EC2. The `PROD_` values are consumed by `docker-compose.prod.yml`; local Compose variables in the same example remain separate.

| Variable | Purpose |
| --- | --- |
| `PROD_IMAGE_TAG` | Shared backend and frontend ECR tag. Initially `8`. |
| `PROD_MYSQL_DATABASE` | Dedicated production schema name. |
| `PROD_MYSQL_USER` | Application DB user. |
| `PROD_MYSQL_PASSWORD` | Application DB password. |
| `PROD_MYSQL_ROOT_PASSWORD` | MySQL root password, used by MySQL initialization and its health check. |
| `PROD_JWT_SECRET` | Base64-encoded random signing key. The current `JwtService` Base64-decodes it and requires at least 32 bytes of key material. |
| `PROD_JWT_EXPIRATION_MS` | JWT lifetime in milliseconds; defaults to one day. |
| `PROD_BOOTSTRAP_MANAGER_NAME` | Display name for the initial manager. |
| `PROD_BOOTSTRAP_MANAGER_EMAIL` | Initial manager's unique email. Existing matching manager is kept as-is. |
| `PROD_BOOTSTRAP_MANAGER_PASSWORD` | Password used only when the initial manager is created. |
| `PROD_APP_CORS_ALLOWED_ORIGINS` | Comma-separated allowed browser origins, including scheme. Use the public site origin. |

AWS region and bucket are fixed in the production Compose file to `ap-south-1` and `webkorps-training-pdfs-ayush-2026-756536536458-ap-south-1-an` respectively. There are no AWS credential environment variables.

Generate strong secrets on a trusted machine or the EC2 host. For example, this produces a Base64 JWT key from 32 random bytes:

```sh
openssl rand -base64 32
openssl rand -hex 32
```

Use independent values for the JWT secret, both MySQL passwords, and manager password. Do not place real values in source control or send the rendered Compose configuration to others.

## EC2 preparation

Use an EC2 instance in `us-east-1`, with the `WTP-Application-EC2-Role` instance profile attached. Confirm this role can pull the two ECR repositories and access only the required S3 bucket operations. Configure the instance security group to allow TCP 80 from the intended clients (and SSH only from trusted admin addresses). Do not add inbound rules for TCP 3306 or 8080. Ensure the instance has outbound HTTPS access to ECR, S3, and package repositories.

Install Docker Engine, the Docker Compose v2 plugin, and AWS CLI for the chosen EC2 operating system. Add the administrative login to the Docker group if desired, then reconnect; Docker group membership is root-equivalent. Verify:

```sh
docker --version
docker compose version
aws --version
aws sts get-caller-identity
```

The caller identity should be the attached application role. Do not configure access keys or mount `~/.aws` into containers.

Put this repository's deployment files on the instance in `/opt/wtp` (or another stable deployment directory). Create `.env.prod` there from `.env.example`; fill every production placeholder, set a unique manager email, and set `PROD_APP_CORS_ALLOWED_ORIGINS` to the public URL. Restrict access:

```sh
cd /opt/wtp
umask 077
cp .env.example .env.prod
chmod 600 .env.prod
${EDITOR:-vi} .env.prod
```

The root `.gitignore` ignores `.env.prod`. Do not copy the developer `.env` to EC2.

## Authenticate and start

Authenticate Docker to ECR with the instance role, then validate and start the stack:

```sh
aws ecr get-login-password --region us-east-1 |
  docker login --username AWS --password-stdin 756536536458.dkr.ecr.us-east-1.amazonaws.com

cd /opt/wtp
docker compose --env-file .env.prod -f docker-compose.prod.yml config -q
docker compose --env-file .env.prod -f docker-compose.prod.yml pull
docker compose --env-file .env.prod -f docker-compose.prod.yml up -d
```

`config -q` validates the Compose model without printing interpolated secrets. The first `up` creates the named volumes and initializes the new, dedicated MySQL schema. MySQL's `MYSQL_DATABASE`, `MYSQL_USER`, and password variables initialize a fresh data directory only; changing them later does not change credentials in an existing volume.

Spring activates the `docker` profile. Flyway is enabled, applies pending versioned migrations on backend startup, and has `clean` disabled. Hibernate uses `ddl-auto=validate`; it validates the schema after migration and does not create or alter it. Keep this production database separate from any existing database. Do not remove the volumes when replacing containers.

The `wtp-backend` service waits for MySQL's health check, then runs Flyway and starts the application. The frontend waits for the backend's `/actuator/health` health check. Spring Security already permits that health endpoint and retains JWT and role authorization for application routes.

## Health, logs, and troubleshooting

Check service health and status:

```sh
docker compose --env-file .env.prod -f docker-compose.prod.yml ps
curl --fail http://127.0.0.1/
docker compose --env-file .env.prod -f docker-compose.prod.yml exec wtp-backend \
  curl --fail http://127.0.0.1:8080/actuator/health
```

Follow logs without dumping environment configuration:

```sh
docker compose --env-file .env.prod -f docker-compose.prod.yml logs -f mysql
docker compose --env-file .env.prod -f docker-compose.prod.yml logs -f wtp-backend
docker compose --env-file .env.prod -f docker-compose.prod.yml logs -f wtp-frontend
```

Common checks:

- **Backend stays unhealthy:** inspect backend startup logs for MySQL readiness, Flyway migration failures, invalid Base64/short JWT key, or missing environment values. Ensure the database user/password match the first initialization and that MySQL is healthy.
- **S3 AccessDenied:** verify the instance profile is attached and its policy allows the needed operations on the configured bucket. The S3 region is `ap-south-1`; credentials should come from instance metadata.
- **ECR pull denied:** check `aws sts get-caller-identity`, region `us-east-1`, repository permissions, and tag availability; repeat the ECR login.
- **Upload returns 413:** Nginx allows 210 MB and the docker profile allows 210 MB multipart requests. The application further limits training PDFs (10 MB), Project Tools PDFs (10 MB), and videos (200 MB). Keep proxy limits at least as high as the corresponding backend request limit.
- **Frontend route refresh fails:** verify the deployed frontend image includes the repository Nginx config with `try_files ... /index.html` and `proxy_pass http://wtp-backend:8080` for `/api/`.

## Updating and rollback

When Jenkins publishes a new matched backend/frontend tag, first back up the database using your approved backup process and review migration compatibility. Update `PROD_IMAGE_TAG` in `.env.prod`, then pull and recreate:

```sh
cd /opt/wtp
docker compose --env-file .env.prod -f docker-compose.prod.yml pull
docker compose --env-file .env.prod -f docker-compose.prod.yml up -d
docker compose --env-file .env.prod -f docker-compose.prod.yml ps
docker compose --env-file .env.prod -f docker-compose.prod.yml logs --tail=200 wtp-backend
```

For an application rollback, restore the previous known-good image tag in `.env.prod`, then pull and run the same `pull` and `up -d` commands. The named database and local-file volumes remain attached. Flyway migrations are forward-only here; restoring an older image is safe only if it supports the current schema. For an incompatible migration, restore a coordinated database backup and application version under your recovery plan. Never use `docker compose down -v` for a routine restart or rollback; it deletes persistent volumes. A safe restart is:

```sh
docker compose --env-file .env.prod -f docker-compose.prod.yml restart
```
