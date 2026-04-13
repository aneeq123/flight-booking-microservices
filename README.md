# Flight Booking Microservices

A cloud-native **Flight Booking System** built with **Spring Boot** and **Spring Cloud**. The system is composed of five independent services that together handle flight management, booking creation, service discovery, centralised configuration, and secure API access — all following microservices architecture principles.

The project demonstrates real-world patterns used in production microservices systems: an API Gateway with JWT authentication, service-to-service communication with resilience (circuit breaker + retry), distributed request tracing via correlation IDs, Eureka-based service discovery, and environment-aware configuration management.

---

## Architecture

![Microservices Architecture](docs/architecture.png)

All services register with **Eureka** at startup and pull their configuration from the **Config Server**. External clients (e.g. Postman) communicate only through the **API Gateway** — the internal services are not exposed directly.

| Service          | Port(s)    | Role                                                     |
|------------------|------------|----------------------------------------------------------|
| config-server    | 8888       | Centralised configuration — serves properties to all services at startup |
| eureka-server    | 8761       | Service registry — all services register and discover each other here |
| api-gateway      | 8080       | Single entry point — handles JWT auth and routes requests |
| flight-service   | 8081       | Manages flight data — CRUD REST API with H2 database     |
| booking-service  | 8082, 8083 | Manages bookings — calls flight-service internally, supports two instances for load balancing |

---

## Key Features

- **JWT Authentication** — all API endpoints are secured; a token is issued via `/auth/login` and validated on every request at the gateway
- **Service Discovery** — Netflix Eureka registry; services are resolved by name (`lb://FLIGHT-SERVICE`) rather than hardcoded URLs
- **Centralised Configuration** — Spring Cloud Config Server; all service properties live in `config-repo` and are loaded at startup
- **Circuit Breaker & Retry** — Resilience4j protects booking-service when calling flight-service; retries up to 3 times, then opens the circuit and returns a clean error
- **Correlation ID Tracing** — a UUID `X-Correlation-Id` header is generated at the gateway and propagated through every service for end-to-end tracing
- **Load Balancing** — booking-service supports multiple instances; the gateway routes using Eureka-registered instances
- **Environment Profiles** — booking-service has separate `dev` and `prod` config profiles (different log levels, H2 console access, etc.)
- **Data Seeding** — flight-service pre-loads two sample flights on startup for immediate testing

---

## Project Structure

```
flight-booking-microservices/
├── docs/                              # Architecture diagram and screenshots
├── config-repo/                       # Config properties for all services
│   ├── api-gateway.properties
│   ├── flight-service.properties
│   ├── booking-service.properties
│   ├── booking-service-dev.properties
│   └── booking-service-prod.properties
├── config-server/                     # Spring Cloud Config Server
├── eureka-server/                     # Netflix Eureka Service Registry
├── api-gateway/                       # API Gateway + JWT security
│   └── src/main/java/com/tus/apigateway/
│       ├── controller/AuthController  # POST /auth/login
│       ├── filter/JwtAuthenticationFilter
│       ├── filter/CorrelationIdFilter
│       └── security/JwtService
├── flight-service/                    # Flight microservice
│   └── src/main/java/com/tus/flightservice/
│       ├── controller/FlightController
│       ├── service/FlightService
│       ├── entity/Flight
│       └── DataLoader              # Seeds sample flights on startup
└── booking-service/                   # Booking microservice
    └── src/main/java/com/tus/bookingservice/
        ├── controller/BookingController
        ├── service/BookingService
        ├── client/FlightClient     # Resilience4j circuit breaker + retry
        ├── entity/Booking
        └── exception/GlobalExceptionHandler
```

---

## Tech Stack

| Technology                    | Version        | Purpose                                      |
|-------------------------------|----------------|----------------------------------------------|
| Java                          | 17             | Language                                     |
| Spring Boot                   | 3.5.13         | Microservice framework                       |
| Spring Cloud Config           | 2025.0.2       | Centralised configuration management        |
| Spring Cloud Netflix Eureka   | 2025.0.2       | Service discovery and registry              |
| Spring Cloud Gateway MVC      | 2025.0.2       | API Gateway and request routing             |
| Spring Security               | (Boot managed) | Security filter chain                       |
| JJWT                          | 0.11.5         | JWT token generation and validation         |
| Resilience4j                  | (Boot managed) | Circuit breaker and retry                   |
| Spring Data JPA               | (Boot managed) | ORM / database access layer                 |
| H2 Database                   | (Boot managed) | In-memory database (one per service)        |
| Maven                         | 3.8+           | Build tool                                  |

---

## IDE & Development Environment

Developed using **Eclipse IDE** with the Spring Tools 4 (STS4) plugin. The project is fully compatible with:
- **IntelliJ IDEA** (import as Maven project)
- **VS Code** (with Java Extension Pack)
- **Eclipse** (with Spring Tools 4 plugin)

Each service is an independent Maven project and can be opened and run separately.

---

## Prerequisites

- **Java 17** or higher
- **Maven 3.8+** (or use the included `mvnw` wrapper — no installation needed)

---

## Running the Application

### Start services in order

Each service must be started from its own directory. Use the Maven wrapper:

```bash
# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

**Start order — each service depends on the previous:**

```
1. config-server    → port 8888   (all others fetch config from here first)
2. eureka-server    → port 8761
3. api-gateway      → port 8080
4. flight-service   → port 8081
5. booking-service  → port 8082
```

### Run a second booking-service instance (load balancing)

```bash
# Windows
set PORT=8083 && mvnw.cmd spring-boot:run

# macOS / Linux
PORT=8083 ./mvnw spring-boot:run
```

### Verify all services are registered

Open the Eureka dashboard at [http://localhost:8761](http://localhost:8761) — all four services should appear as `UP`:

![Eureka dashboard showing all registered services](docs/fig2-eureka-dashboard.png)

---

## API Reference

### Authentication

All `/api/**` endpoints require a valid JWT token. Requests without one are rejected:

![Unauthorised request rejected at the API Gateway](docs/fig13-unauthorized-401.png)

**Step 1 — Get a token:**

```http
POST http://localhost:8080/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Step 2 — Use the token on every request:**

```
Authorization: Bearer <token>
```

Once authenticated, requests are processed successfully:

![Successful authenticated request](docs/fig14-jwt-authenticated.png)

---

### Flight Service endpoints

| Method | Endpoint              | Description           |
|--------|-----------------------|-----------------------|
| GET    | `/api/flights`        | List all flights      |
| GET    | `/api/flights/{id}`   | Get a flight by ID    |
| POST   | `/api/flights`        | Create a new flight   |

**Create a flight:**
```http
POST http://localhost:8080/api/flights
Authorization: Bearer <token>
Content-Type: application/json

{
  "flightNumber": "EI101",
  "airline": "Aer Lingus",
  "departureCity": "Dublin",
  "arrivalCity": "London",
  "departureDate": "2025-06-01",
  "departureTime": "10:30",
  "availableSeats": 150,
  "status": "ON_TIME"
}
```

> **Note:** Two flights are pre-loaded on startup — `FR123` (Ryanair, Dublin → London) and `EI456` (Aer Lingus, Dublin → Paris).

---

### Booking Service endpoints

| Method | Endpoint               | Description           |
|--------|------------------------|-----------------------|
| GET    | `/api/bookings`        | List all bookings     |
| GET    | `/api/bookings/{id}`   | Get a booking by ID   |
| POST   | `/api/bookings`        | Create a new booking  |

**Create a booking:**
```http
POST http://localhost:8080/api/bookings
Authorization: Bearer <token>
Content-Type: application/json

{
  "passengerName": "John Doe",
  "passengerEmail": "john@example.com",
  "flightId": 1,
  "seatsBooked": 1,
  "bookingStatus": "CONFIRMED"
}
```

When a booking is created, the booking-service calls the flight-service internally to validate the flight exists before saving:

![Successful booking request through the API Gateway](docs/fig3-booking-success.png)

---

## Resilience — Circuit Breaker & Retry

If the flight-service is down when a booking is attempted, Resilience4j handles the failure gracefully:

![Failed booking — 503 when Flight Service is unavailable](docs/fig7-circuit-breaker-503.png)

**Behaviour:**
1. Booking-service attempts to call flight-service
2. On failure, Resilience4j **retries up to 3 times** with a 2-second wait between attempts
3. Once the failure rate exceeds 50% of calls in the sliding window, the **circuit opens** — subsequent calls immediately return a `503` without hitting flight-service
4. After **10 seconds**, the circuit moves to **half-open** and allows 2 test calls through
5. If those succeed, the **circuit closes** and normal operation resumes

**Configuration** (`config-repo/booking-service.properties`):

```properties
resilience4j.retry.instances.flightService.max-attempts=3
resilience4j.retry.instances.flightService.wait-duration=2s

resilience4j.circuitbreaker.instances.flightService.sliding-window-size=5
resilience4j.circuitbreaker.instances.flightService.failure-rate-threshold=50
resilience4j.circuitbreaker.instances.flightService.wait-duration-in-open-state=10s
resilience4j.circuitbreaker.instances.flightService.permitted-number-of-calls-in-half-open-state=2
```

---

## Correlation ID Tracing

Every incoming request is assigned a unique `X-Correlation-Id` (UUID) by the gateway. This ID is:

- Added to the request by the gateway's `CorrelationIdFilter` if not already present
- Logged at each service (gateway, booking-service, flight-service) with the method, path and correlation ID
- Forwarded by booking-service to flight-service on internal calls

This allows a single user request to be traced across all service logs:

![Booking request showing X-Correlation-Id header propagation](docs/fig9-correlation-id.png)

---

## H2 In-Memory Databases

Each service has its own isolated database. The H2 console is available in the **dev profile** (disabled in prod):

| Service         | Console URL                        | JDBC URL                 |
|-----------------|------------------------------------|--------------------------|
| flight-service  | http://localhost:8081/h2-console   | `jdbc:h2:mem:flightdb`   |
| booking-service | http://localhost:8082/h2-console   | `jdbc:h2:mem:bookingdb`  |

---

## Configuration Management

All service properties are stored in `config-repo/` and served by the config-server at startup. No properties are hardcoded inside individual services.

| File                              | Used by                              |
|-----------------------------------|--------------------------------------|
| `api-gateway.properties`          | API Gateway (ports, routes, JWT config) |
| `flight-service.properties`       | Flight Service (port, DB, Eureka)    |
| `booking-service.properties`      | Booking Service (port, DB, Resilience4j) |
| `booking-service-dev.properties`  | Dev overrides (DEBUG logging, H2 console on) |
| `booking-service-prod.properties` | Prod overrides (INFO logging, H2 console off) |
