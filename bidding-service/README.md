# Customs eBid - Bidding Service

## 1. Overview

The Customs eBid Bidding Service is a Spring Boot microservice responsible for managing normal bidding, automatic bidding, bid validation, current bid caching, concurrency control, and auction winner determination.

It is part of the Customs eBid Secure Enterprise E-Auction Platform for Sri Lanka Customs.

The service communicates with PostgreSQL, Redis, Apache Kafka, and the Auction Service.

## 2. Main Features

- Normal bid submission and validation.
- Automatic bidding configuration and execution.
- Private maximum amount protection.
- Minimum bid increment validation.
- Bid idempotency to prevent duplicate requests.
- Concurrency handling using PostgreSQL transaction locking.
- Redis-based current bid caching.
- Redis availability monitoring and cache recovery.
- Auction winner determination.
- Auction result persistence.
- WinnerDeclared Kafka event publishing.
- JWT-based authentication and role-based authorization.

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4.1.1 | Application framework |
| Spring Security | Authentication and authorization |
| JWT | Token-based authentication |
| PostgreSQL 18.6 | Relational database |
| Spring Data JPA | Database persistence |
| Redis | Current bid caching |
| Apache Kafka 4.4.0 | Winner event publishing |
| Maven Wrapper | Dependency management and build |
| Docker | Containerization |

## 4. Application Configuration

| Configuration | Value |
|---|---|
| Application name | bidding-service |
| Application port | 8083 |
| Database name | bidding_db |
| PostgreSQL port | 5432 |
| Redis port | 6379 |
| Kafka broker | localhost:9092 |
| Default active profile | mock-auction |

### Required Environment Variables

The application uses the following environment variables:

| Variable | Description |
|---|---|
| `DB_PASSWORD` | PostgreSQL database password |
| `JWT_SECRET` | Base64-encoded JWT signing secret supplied by the Auth Service |
| `JWT_ALGORITHM` | JWT signing algorithm (HS256) |
| `JWT_SECRET_BASE64` | Indicates whether the JWT secret is Base64 encoded |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address |

Default JWT settings:

```properties
JWT_ALGORITHM=HS256
JWT_SECRET_BASE64=true
```

The Bidding Service must use the same JWT signing secret as the Auth Service.

Never commit actual passwords, JWT secrets, access tokens, or other sensitive configuration values to Git.

## 5. Running Locally

### Prerequisites

Make sure the following are installed and available:

- Java 21
- PostgreSQL
- Redis
- Apache Kafka
- Git

Create the PostgreSQL database:

```sql
CREATE DATABASE bidding_db;
```

Ensure PostgreSQL, Redis, and Kafka are running before starting the application.

Configure the required environment variables in the terminal before running the application.

### Build the Application

Windows PowerShell:

```powershell
.\mvnw.cmd clean package
```

### Run the Application

```powershell
.\mvnw.cmd spring-boot:run
```

The service runs at:

`http://localhost:8083`

The default application profile is `mock-auction`.

## 6. Main API Endpoints

| HTTP Method | Endpoint | Description |
|---|---|---|
| POST | `/api/bids` | Submit a normal bid |
| POST | `/api/auto-bids` | Create or update automatic bidding configuration |
| DELETE | `/api/auto-bids/{id}` | Cancel an automatic bidding configuration |
| GET | `/api/auctions/{auctionId}/result` | Retrieve auction winner result |

### Authentication

Protected endpoints require a valid JWT Bearer token.

Example authorization header:

```http
Authorization: Bearer <JWT_TOKEN>
```

Bid submission and automatic bidding operations require the appropriate bidder authority.

The authenticated user's ID is checked against the bidder ID supplied in the request.

## 7. Automatic Bidding

The automatic bidding mechanism allows bidders to configure a maximum bidding amount.

The maximum amount is stored in the Bidding Service database and used internally by the automatic bidding engine.

Private maximum amounts are not included in the automatic bid creation response or the WinnerDeclared Kafka event payload.

Automatic bidding processing also supports recovery after service interruptions.

## 8. Redis Caching and Recovery

Redis stores the current highest bid for an auction.

The Bidding Service uses PostgreSQL as the persistent data store.

When Redis is unavailable, bid persistence can continue through PostgreSQL. The service monitors Redis availability and performs cache recovery when Redis becomes available again.

## 9. Kafka WinnerDeclared Event

The Bidding Service publishes winner information to the Kafka topic:

`winner-declared`

The event contains:

```json
{
  "auction_id": "UUID",
  "winner_id": "UUID",
  "winning_bid_id": "UUID",
  "winning_amount": 25000.00
}
```

The publisher checks for pending winner events every 10 seconds.

After successful publishing, the corresponding auction result is marked as sent.

Failed publishing attempts remain pending for retry.

The event does not contain the bidder's private automatic bidding maximum amount.

Refer to `KAFKA_VERIFICATION.md` for the local Kafka verification procedure and results.

## 10. Docker

The Bidding Service includes a multi-stage Dockerfile using Java 21.

### Build Docker Image

From the Bidding Service directory:

```powershell
docker build -t customs-ebid-bidding-service .
```

### Docker Environment Configuration

When running the application inside Docker Desktop on Windows, use `host.docker.internal` to access PostgreSQL, Redis, and Kafka running on the host.

Create a local `.env` file in the Bidding Service directory.

Example configuration:

```properties
DB_PASSWORD=your_database_password
JWT_SECRET=your_base64_encoded_jwt_secret
JWT_ALGORITHM=HS256
JWT_SECRET_BASE64=true
SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/bidding_db
SPRING_DATA_REDIS_HOST=host.docker.internal
KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9092
SPRING_PROFILES_ACTIVE=mock-auction
```

Replace the placeholder values with the actual configuration values. Obtain the JWT secret securely from the Auth Service team member.

Do not commit `.env` to the repository.

### Run Docker Container

```powershell
docker run -d --name customs-ebid-bidding-service -p 8083:8083 --env-file .env customs-ebid-bidding-service
```

### View Container Logs

```powershell
docker logs -f customs-ebid-bidding-service
```

### Stop Container

```powershell
docker stop customs-ebid-bidding-service
```

### Remove Container

```powershell
docker rm customs-ebid-bidding-service
```

PostgreSQL, Redis, and Kafka must be running and reachable from the container.

Docker image build and Docker runtime verification are separate checks. Successful image creation alone does not establish that the container can connect to every external service.

## 11. Testing

Run the complete test suite:

```powershell
.\mvnw.cmd test
```

### Latest Automated Test Results

The full Bidding Service test suite was executed on 27 December 2026.

| Metric | Result |
|---|---:|
| Test classes | 13 |
| Tests run | 83 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | SUCCESS |

The automated tests cover:

- Bid controller integration.
- Auto-bid controller integration.
- Automatic bidding engine.
- Automatic bidding configuration and validation.
- Automatic bidding recovery.
- Current bid cache behavior.
- Redis service and recovery.
- Winner determination.
- Winner determination integration.
- Winner event publisher.
- Repository read-only behavior.

These results describe the test suite execution on the date above. Rerun the tests after subsequent code changes.

## 12. Security Considerations

- Protected endpoints require JWT authentication.
- Role-based authorization is enforced for bidder operations.
- The authenticated bidder identity is checked against the request.
- Invalid, missing, and expired tokens are rejected.
- Private automatic bidding maximum amounts are excluded from the inspected API responses and WinnerDeclared event payload.
- Application secrets must be provided through environment variables.
- Actual JWT signing keys must never be committed to Git.

Local JWT integration tests have passed. Final cross-service verification using the actual shared signing key from the Auth Service remains part of the integration work.

## 13. Integration Status and Limitations

The Bidding Service contains an Auction Service client for retrieving auction details.

The following cross-service checks remain subject to final integration verification:

- A live bid against a valid, unexpired ACTIVE auction.
- JWT verification using the actual shared Auth Service signing key.
- Actual WinnerDeclared event publishing from the Docker container.

The downstream Audit Service Kafka consumer integration has been verified, including persistence of a WINNER_DECLARED record in notification_db.audit_logs.

The automatic bidding business rules have been verified:
- The first automatic bid uses the auction starting price.
- When maximum amounts are equal, the earlier-created automatic bid receives priority.

Docker runtime, PostgreSQL connectivity, Redis availability, HTTP security enforcement, and isolated Kafka broker producer/consumer connectivity have been verified. Actual WinnerDeclared publishing from the Docker container remains unverified.

Downstream Notification and Audit Service consumer integration has been independently verified, including persistence of a WINNER_DECLARED record in notification_db.audit_logs. The local Kafka console consumer verification and isolated Docker Kafka test are separate verification activities.

## 14. Additional Documentation

Refer to the following documents:

- `KAFKA_VERIFICATION.md` - Kafka WinnerDeclared event verification.
- `HELP.md` - Additional project help and guidance.

## 15. Project Safety

- Never commit database passwords or JWT secrets.
- Do not expose private automatic bidding maximum amounts.
- Do not modify Auth Service functionality as part of Bidding Service development.
- Keep API contracts consistent with the other project services.
- Verify changes with the test suite before submitting a pull request.