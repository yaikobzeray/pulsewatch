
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
- Database constraints, indexes, and cascading deletes.
- Perform manual health checks for registered monitors.
- Automatically schedule health checks for active monitors.
- Track HTTP status codes, response times, and check results.
- Persist health-check history in PostgreSQL.
- Test repository, service, controller, and application integration layers.
- Run automated tests through GitHub Actions CI.

## Tech stack

Java 21 · Spring Boot 4 · Spring MVC · Spring Data JPA · Spring RestClient · PostgreSQL 17 · Flyway · Maven · Docker · Docker Compose · JUnit 6 · Mockito · Testcontainers · GitHub Actions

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
```

### 3. Start the application

```bash
./mvnw spring-boot:run
```

Docker Compose is used to start PostgreSQL automatically during local development.

### 4. Verify it works

The application runs at:

`http://localhost:8080`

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

## Run with Docker

You can also run the complete application and PostgreSQL database using Docker Compose.

### Requirements

- Docker Engine
- Docker Compose

### 1. Configure environment variables

```bash
cp .env.example .env
```

### 2. Build the application JAR

The current Dockerfile copies the already-built JAR from the `target` directory, so build it first:

```bash
./mvnw -DskipTests package
```

### 3. Start the complete application

```bash
docker compose -f compose.app.yaml up --build
```

Docker Compose starts PostgreSQL and PulseWatch. The application waits until PostgreSQL is healthy before starting.

### 4. Access the API

`http://localhost:8080/api/monitors`

### 5. Stop the application

```bash
docker compose -f compose.app.yaml down
```

The PostgreSQL data volume is preserved when containers are stopped.

## API

| Method | Path | Description | Response |
|---|---|---|---|
| POST | `/api/monitors` | Create a monitor | 201, 400 |
| GET | `/api/monitors` | Retrieve all monitors | 200 |
| GET | `/api/monitors/{id}` | Retrieve a monitor by ID | 200, 404 |
| GET | `/api/monitors/active` | Retrieve active monitors | 200 |
| PUT | `/api/monitors/{id}` | Update an existing monitor | 200, 400, 404 |
| DELETE | `/api/monitors/{id}` | Delete a monitor | 204, 404 |
| POST | `/api/monitors/{id}/check` | Perform a manual health check | 200, 404 |

## Health checks

PulseWatch supports both manual and scheduled health checks.

- Manual checks can be triggered through the API.
- Scheduled checks automatically process active monitors when they are due.
- Each check records its result, HTTP status code, response time, and timestamp.
- Check history is stored in PostgreSQL.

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

- [ ] Incident detection after consecutive failures.
- [ ] Incident management and notifications.
- [ ] JWT authentication and authorization.
- [ ] Kafka event processing.
- [ ] Actuator metrics and observability.
- [ ] AI-powered monitoring assistant using historical check data.
