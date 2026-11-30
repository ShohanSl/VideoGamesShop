# Deployment to Render

This project is prepared for Docker, Docker Compose, Render hosting, and GitHub Actions CI/CD.

## Local Docker Run

1. Copy `.env.example` to `.env` and adjust credentials if needed.
2. Start the app and PostgreSQL:

```bash
docker compose up --build
```

3. Open:

```text
http://localhost:8080
http://localhost:8080/swagger-ui.html
http://localhost:8080/actuator/health
```

## Environment Variables

Local and production configuration is controlled through environment variables:

```text
PORT
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_JPA_HIBERNATE_DDL_AUTO
DATABASE_URL
JWT_SECRET
JWT_EXPIRATION_SECONDS
APP_BOOTSTRAP_ADMIN_USERNAME
APP_BOOTSTRAP_ADMIN_PASSWORD
APP_DEMO_SEED_ENABLED
```

For local Docker Compose, `.env` also controls:

```text
DB_NAME
DB_USERNAME
DB_PASSWORD
DB_PORT
APP_PORT
```

## Database Migrations

Database schema is managed by Flyway (`src/main/resources/db/migration/V1__init_schema.sql` and `V2__shopping_cart_and_order_payment.sql`), and Hibernate runs in `validate` mode by default.

## Render Hosting

Deployment target: Render.

The repository contains `render.yaml`, a Render Blueprint that creates:

- a Docker web service named `videogames-shop`
- a free PostgreSQL database named `videogames-shop-db`
- a healthcheck path: `/actuator/health`
- generated production `JWT_SECRET`
- initial admin bootstrap credentials (`APP_BOOTSTRAP_ADMIN_USERNAME`, `APP_BOOTSTRAP_ADMIN_PASSWORD`)
- disabled automatic deploys, so GitHub Actions controls deployment with the Render deploy hook

Steps:

1. Push the repository to GitHub.
2. In Render, create a new Blueprint from this repository and provide `APP_BOOTSTRAP_ADMIN_PASSWORD`.
3. Render will read `render.yaml`, build the Docker image, create PostgreSQL, apply Flyway migrations, and start the app.
4. In the Render service settings, keep the healthcheck path as `/actuator/health`.

## GitHub Actions CI/CD

Workflow file: `.github/workflows/cicd.yml`.

It performs:

- frontend build
- backend package
- `./mvnw -B verify` (unit, MVC, JPA, Testcontainers PostgreSQL integration tests, Checkstyle, and JaCoCo)
- Docker image build and push to GHCR
- deploy trigger to Render
- public healthcheck after deploy

Add these repository secrets in GitHub:

```text
RENDER_DEPLOY_HOOK_URL
RENDER_APP_URL
```
