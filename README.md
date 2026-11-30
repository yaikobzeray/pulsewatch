![PulseWatch CI](https://github.com/yaikobzeray/pulsewatch/actions/workflows/ci.yml/badge.svg)

# PulseWatch
A REST API for managing website and API availability monitors, built with Java and Spring Boot.
## What works today

- Create, retrieve, update, and delete monitors.
- Retrieve all monitors and active monitors.
- Validate incoming requests.
- Handle errors using standardized `ProblemDetail` responses.
- Persist data in PostgreSQL.
- Manage database schema changes with Flyway.
- Database constraints and cascading deletes defined in Flyway migrations.
- `check_result` table prepared for upcoming health-check functionality.
- Test repository, service, controller, and application integration layers.
- Run automated tests through GitHub Actions CI.
## Tech stack
Java 21 · Spring Boot 4 · Spring MVC · Spring Data JPA · PostgreSQL 17 · Flyway · Maven · Docker Compose · JUnit 5 · Mockito · Testcontainers · GitHub Actions
## Run it locally

### Requirements

- Java 21
- Docker Engine
- Git

### 1. Clone the repository

```bash
git clone https://github.com/yaikobzeray/pulsewatch.git
cd pulsewatch
```

### 2. Configure environment variables

Copy the example environment file:

```bash
cp .env.example .env
````

### 3. Start the application

```bash
./mvnw spring-boot:run
```

Docker Compose is used for the PostgreSQL database.

### 4. Verify it works

The application runs locally at:
``markdown
Create a monitor:

```bash
curl -i -X POST http://localhost:8080/api/monitors \
  -H "Content-Type: application/json" \
  -d '{"name":"Example","url":"https://example.com","checkIntervalSeconds":60}'
  ```
Retrieve all monitors:
```bash
curl http://localhost:8080/api/monitors
```
You can test the API using IntelliJ HTTP Client, curl, or Postman.

## API

| Method | Path | Description | Response |
|---|---|---|---|
| POST | `/api/monitors` | Create a monitor | 201, 400 |
| GET | `/api/monitors` | Retrieve all monitors | 200 |
| GET | `/api/monitors/{id}` | Retrieve a monitor by ID | 200, 404 |
| GET | `/api/monitors/active` | Retrieve active monitors | 200 |
| PUT | `/api/monitors/{id}` | Update an existing monitor | 200, 400, 404 |
| DELETE | `/api/monitors/{id}` | Delete a monitor | 204, 404 |

## Tests

Run the complete test suite:

```bash
./mvnw -B verify
```

Docker must be running because integration and repository tests use Testcontainers to launch a disposable PostgreSQL database.

Test coverage includes:

- Service unit tests using Mockito.
- Controller tests using MockMvc.
- Repository tests against PostgreSQL.
- Full application integration tests.
- Request validation and error handling.
- Database constraints and cascading deletes.

## Roadmap

- [ ] Scheduled health checks.
- [ ] HTTP response and latency tracking.
- [ ] Incident detection.
- [ ] Deployment.
- [ ] JWT authentication and authorization.
- [ ] Kafka event processing.
- [ ] AI-powered monitoring assistant.