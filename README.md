# Payment Service

## Local configuration

Copy `.env.example` to `.env` and set `DB_PASSWORD` to a local database password. `.env` is ignored by Git; Spring Boot and Docker Compose load its settings automatically.

Start PostgreSQL with `docker compose up -d`, then run the service with `./mvnw spring-boot:run`.
