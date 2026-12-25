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
- Register users and authenticate using JWT.
- Protect API endpoints using stateless JWT authentication.
- Validate monitor targets to prevent requests to private and internal network addresses.
- Validate monitor destinations immediately before outbound health-check requests.
- Disable automatic HTTP redirects to prevent redirect-based SSRF bypasses.
- Test repository, service, controller, security, and application integration layers.
- Run automated tests through GitHub Actions CI.

## Tech stack

Java 21 · Spring Boot 4 · Spring MVC · Spring Security · OAuth2 Resource Server · Spring Data JPA · Spring RestClient · PostgreSQL 17 · Flyway · Maven · Docker · Docker Compose · JUnit 6 · Mockito · Testcontainers · GitHub Actions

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

Make sure your `.env` contains a valid `PULSEWATCH_JWT_SECRET` value.

### 3. Start the application

Load the environment variables and start Spring Boot:

```bash
set -a
source .env
set +a

./mvnw spring-boot:run
```

Docker Compose is used to start PostgreSQL automatically during local development.

### 4. Register a user

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"StrongPassword123!"}'
```

### 5. Log in

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"StrongPassword123!"}'
```

The response contains an access token.

### 6. Access protected endpoints

Include the access token in the `Authorization` header:

```bash
curl -i http://localhost:8080/api/monitors \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

Access tokens expire after 3600 seconds (1 hour).

### 7. Verify it works

The application runs at:

`http://localhost:8080`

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

Ensure `.env` contains a valid `PULSEWATCH_JWT_SECRET`.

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

`http://localhost:8080`

### 5. Stop the application

```bash
docker compose -f compose.app.yaml down
```

The PostgreSQL data volume is preserved when containers are stopped.

## Authentication

PulseWatch uses stateless JWT-based authentication.

| Method | Path | Description | Access |
|---|---|---|---|
| POST | `/api/auth/register` | Register a new user | Public |
| POST | `/api/auth/login` | Authenticate and receive a JWT | Public |
| GET | `/api/auth/me` | Retrieve the authenticated user's details | Authenticated |

All endpoints except registration and login require a valid Bearer token.

Unauthenticated requests receive `401 Unauthorized` responses using the `application/problem+json` media type.

## API

| Method | Path | Description | Response |
|---|---|---|---|
| POST | `/api/monitors` | Create a monitor | 201, 400, 401 |
| GET | `/api/monitors` | Retrieve all monitors | 200, 401 |
| GET | `/api/monitors/{id}` | Retrieve a monitor by ID | 200, 401, 404 |
| GET | `/api/monitors/active` | Retrieve active monitors | 200, 401 |
| PUT | `/api/monitors/{id}` | Update an existing monitor | 200, 400, 401, 404 |
| DELETE | `/api/monitors/{id}` | Delete a monitor | 204, 401, 404 |
| POST | `/api/monitors/{id}/check` | Perform a manual health check | 200, 401, 404 |

All monitor endpoints require authentication.

## Health checks

PulseWatch supports both manual and scheduled health checks.

- Manual checks can be triggered through the API.
- Scheduled checks automatically process active monitors when they are due.
- Each check records its result, HTTP status code, response time, and timestamp.
- Check history is stored in PostgreSQL.
- Monitor destinations are validated immediately before each outbound request.
- Automatic HTTP redirects are disabled.

## Security

### Server-Side Request Forgery (SSRF) protection

PulseWatch validates monitor URLs to reduce the risk of Server-Side Request Forgery (SSRF).

The following protections are implemented:

- Only absolute HTTP and HTTPS URLs are accepted.
- URLs containing embedded credentials are rejected.
- Invalid ports and malformed URLs are rejected.
- Private, loopback, link-local, multicast, and other non-public IP addresses are blocked by default.
- All resolved DNS addresses are checked. A hostname is rejected if any resolved address is blocked.
- Monitor destinations are validated again immediately before health checks.
- Automatic HTTP redirects are disabled, preventing redirects from silently reaching unvalidated destinations.
- Blocked targets produce failed health-check results without making the outbound HTTP request.

### Local development

Private targets are disabled by default:

```properties
pulsewatch.checks.allow-private-targets=false
```

For local development, the `local` Spring profile enables private targets:

```properties
pulsewatch.checks.allow-private-targets=true
```

Only enable this setting in trusted local development environments. Do not enable it in production.

### Remaining limitations and deployment considerations

DNS validation and the subsequent HTTP connection are separate operations. A DNS response could change between validation and connection, creating a DNS rebinding or time-of-check-to-time-of-use (TOCTOU) risk.

For production deployments, enforce outbound network restrictions at the infrastructure level:

- Block access to loopback, private, link-local, and internal network ranges.
- Explicitly block cloud metadata endpoints.
- Restrict outbound traffic to approved destinations where practical.
- Do not rely exclusively on application-level DNS validation.

These network controls provide an additional layer of protection beyond URL validation.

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
- JWT authentication and authorization tests.
- Request validation and error handling.
- SSRF monitor-target validation.
- Database constraints and cascading deletes.

## Roadmap

- [ ] Incident detection after consecutive failures.
- [ ] Incident management and notifications.
- [x] JWT authentication and API protection.
- [ ] Kafka event processing.
- [ ] Actuator metrics and observability.
- [ ] AI-powered monitoring assistant using historical check data.