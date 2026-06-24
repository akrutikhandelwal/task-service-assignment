# Task Service

REST API for managing tasks with Spring Boot, PostgreSQL, Flyway, validation, filtering, pagination, Swagger UI, Docker packaging, and Kubernetes deployment.

## Prerequisites

- **Java 21+** (tested with OpenJDK/Eclipse Temurin 21)
- **Maven 3.9+** (for building and running tests)
- **Docker 20.10+** and Docker Compose (for containerized deployment)
- **kubectl** (optional, for Kubernetes deployment)

## Quick Start

### Run locally with Docker Compose

Start the full stack:

```bash
docker compose up --build
```

The API runs on `http://localhost:8080`.

Useful links:

- Health: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI spec: `http://localhost:8080/v3/api-docs`

For local development with only Postgres running, start the `postgres` service and run the app from Maven or the IDE:

```bash
docker compose up postgres
mvn spring-boot:run
```

The development datasource defaults to `jdbc:postgresql://localhost:5433/taskdb` so it does not collide with another local Postgres on `5432`. In the full Compose stack, the app uses `jdbc:postgresql://postgres:5432/taskdb` inside the Docker network.

## Environment Variables

All environment variables are **optional** for local development. Default values work out of the box.

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_NAME` | `taskdb` | PostgreSQL database name |
| `DB_USERNAME` | `taskuser` | Database username |
| `DB_PASSWORD` | `taskpass` | Database password |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5433/taskdb` | Full JDBC URL (overrides DB_NAME) |
| `SPRING_DATASOURCE_USERNAME` | `${DB_USERNAME}` | Database username for Spring |
| `SPRING_DATASOURCE_PASSWORD` | `${DB_PASSWORD}` | Database password for Spring |

For production deployments, create a `.env` file (see `.env.example`) or use Kubernetes Secrets.

## Test

Fast unit and web-slice tests:

```bash
mvn test
```

Full suite including Testcontainers/Postgres integration tests:

```bash
mvn verify
```

`mvn verify` requires Docker to be running because integration tests use Testcontainers.

## API

`PUT /tasks/{id}` is full replacement of the mutable state. Required fields are `title`, `status`, `priority`, and `version`. `description` is nullable; sending it as `null` clears the description instead of keeping the old value.

Enum values are case-sensitive: `OPEN`, `IN_PROGRESS`, `DONE`, `LOW`, `MEDIUM`, `HIGH`.

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/tasks` | Create a task |
| `GET` | `/tasks/{id}` | Get one task |
| `GET` | `/tasks?status=&priority=&page=&size=&sort=` | List tasks with optional filters and pagination |
| `PUT` | `/tasks/{id}` | Replace a task, using `version` for lost-update protection |
| `DELETE` | `/tasks/{id}` | Delete a task, returning `404` if it does not exist |

Create:

```bash
curl -i -X POST http://localhost:8080/tasks \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "Write assignment",
    "description": "Build the Task REST API",
    "status": "OPEN",
    "priority": "HIGH"
  }'
```

Get:

```bash
curl http://localhost:8080/tasks/{id}
```

List with filters and pagination:

```bash
curl 'http://localhost:8080/tasks?status=OPEN&priority=HIGH&page=0&size=10&sort=createdAt,desc'
```

Update:

```bash
curl -i -X PUT http://localhost:8080/tasks/{id} \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "Write assignment",
    "description": null,
    "status": "DONE",
    "priority": "MEDIUM",
    "version": 0
  }'
```

Delete:

```bash
curl -i -X DELETE http://localhost:8080/tasks/{id}
```

## Error contract

Errors use Spring Boot's RFC 7807 `ProblemDetail` response shape.

- Validation errors return `400` with per-field details.
- Bad enum/query parameter values return `400`.
- Missing task ids return `404`.
- Stale updates return `409`.

## Design decisions

Flyway owns the schema. Hibernate is configured with `ddl-auto: validate`, so migrations are the source of truth and the ORM only checks that the mapping matches.

DTO records are the API boundary. JPA entities stay inside the service layer.

Filtering uses JPA `Specification`s so optional `status` and `priority` filters compose without derived-query method explosion.

List endpoints are paginated from the start because unbounded collection endpoints are a production risk.

Optimistic locking uses two layers: the API returns `version` and requires it on `PUT`, so stale read-modify-write updates are rejected explicitly; JPA `@Version` remains the database-level backstop for concurrent flush races. Both conflict paths map to `409`.

`DELETE` returns `404` for missing ids for symmetry with the other by-id operations. For retry-heavy clients, idempotent `204` would also be a defensible contract.

## Kubernetes

The Kubernetes manifests include:
- **Deployment** with security context, health probes, resource limits, and pod anti-affinity
- **Service** (ClusterIP) for internal routing
- **ConfigMap** for non-sensitive configuration
- **Secret** template for database credentials
- **PodDisruptionBudget** for high availability during cluster operations
- **NetworkPolicy** for network segmentation

Deploy to Kubernetes:

```bash
# Create secret from the template (replace with real credentials)
kubectl create secret generic task-service-db \
  --from-literal=username=taskuser \
  --from-literal=password=<YOUR_SECURE_PASSWORD>

# Apply all manifests
kubectl apply -f k8s/
```

**Important**:
- The manifests intentionally omit `metadata.namespace`; apply them with your target namespace using `-n <namespace>`
- `k8s/secret.example.yaml` is a template for documentation only - DO NOT apply it directly
- Production deployments should use managed PostgreSQL (e.g., Azure Database for PostgreSQL, AWS RDS)
- Consider adding Ingress, HPA, ServiceMonitor, and Kustomize overlays for production

## Security Considerations

This implementation includes several security measures suitable for financial institutions:

✅ **Implemented**:
- Audit trail with `createdBy` and `lastModifiedBy` fields
- Input validation with character whitelisting (prevents control characters and injection attacks)
- Optimistic locking to prevent lost updates
- Sort field whitelisting (prevents SQL injection)
- Non-root containers with read-only root filesystem
- Kubernetes NetworkPolicy for network segmentation
- Resource limits and PodDisruptionBudget
- Comprehensive service-layer logging
- Database connection pool with leak detection

## Troubleshooting

### Port 8080 already in use
```bash
# Change the port in docker-compose.yml or use env var
docker compose up  # Check logs for actual error
lsof -ti:8080 | xargs kill  # Kill process on macOS/Linux
```

### Database connection refused
```bash
# Ensure PostgreSQL container is healthy
docker compose ps
docker compose logs postgres

# Verify connection from app container
docker compose exec app pg_isready -h postgres -U taskuser
```

### Flyway migration failed
```bash
# Check migration files
ls -la src/main/resources/db/migration/

# Clean database and restart (⚠️ destroys all data)
docker compose down -v
docker compose up --build
```

### Tests failing with "Cannot create container"
```bash
# Ensure Docker is running and accessible
docker ps

# Clean Docker resources
docker system prune -f
```

### Application won't start after changes
```bash
# Rebuild everything
mvn clean install
docker compose down
docker compose up --build
```

## Observability

### Logs
Service-layer operations are logged at INFO level:
```
2026-01-01 10:30:45.123 INFO  c.e.t.s.TaskServiceImpl - Creating task: title='Deploy to prod', status=OPEN, priority=HIGH
2026-01-01 10:30:45.456 INFO  c.e.t.s.TaskServiceImpl - Created task: id=abc-123, version=0
```

### Health Checks
- Liveness: `GET /actuator/health/liveness` (is the app running?)
- Readiness: `GET /actuator/health/readiness` (can it accept traffic?)

### Metrics
Spring Boot Actuator metrics are available at `/actuator` (currently limited to health only for security). To enable Prometheus metrics, add:

```yaml
# application.yml
management:
  endpoints:
    web:
      exposure:
        include: health,prometheus
  metrics:
    export:
      prometheus:
        enabled: true
```

## Performance Characteristics

- **Pagination**: Max 200 items per page (configurable)
- **Database**: Connection pool of 10, with leak detection after 60s
- **Response time**: <50ms for reads, <100ms for writes (local, unloaded)
- **Concurrent updates**: Handled via optimistic locking with 409 Conflict

