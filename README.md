# Log-Aggregator — Centralized Log Dashboard

A full-stack log aggregation platform that collects, stores, searches, and visualizes logs from multiple microservices in real time. Built with Java 11, Spring Boot 2.7, Apache Kafka, Elasticsearch, and React 17.

---

## Architecture

```
Microservices
     │
     ▼
Kafka Topic (application-logs)
     │
     ▼
Spring Boot 2.7 Consumer
     │
     ├──► Elasticsearch (storage + search)
     │
     └──► WebSocket Push
               │
               ▼
         React 17 Dashboard
```

Log producers publish to a Kafka topic. The Spring Boot consumer reads from Kafka, indexes each log entry into Elasticsearch, and simultaneously broadcasts it via WebSocket so the React dashboard updates in real time — no page refresh needed.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 11 |
| Backend Framework | Spring Boot 2.7 |
| Message Broker | Apache Kafka + Zookeeper |
| Search & Storage | Elasticsearch 7.17 |
| Security | Spring Security + JWT |
| Real-time | WebSocket (STOMP over SockJS) |
| Frontend | React 17, Redux Toolkit |
| Infrastructure | Docker Compose |
| CI/CD | GitHub Actions |

---

## Features

- **Real-time log feed** — new log entries appear on the dashboard instantly via WebSocket
- **Full-text search** — search any keyword across log messages using Elasticsearch inverted index
- **Multi-filter support** — filter by service name, log level (ERROR/WARN/INFO/DEBUG), and environment (dev/staging/prod)
- **Stats dashboard** — live counters for total logs, errors, warnings, info, and debug entries
- **Stack trace viewer** — click any log row to expand and see the full stack trace
- **Log ingestion API** — any microservice can POST logs via HTTP which get published to Kafka
- **Log simulator** — generates realistic fake logs every 2 seconds for demo purposes
- **JWT authentication** — all API endpoints protected with Bearer token authentication

---

## Project Structure

```
logaggregator/
├── log-service/                        # Spring Boot 2.7 backend
│   └── src/main/java/com/logaggregator/
│       ├── LogAggregatorApplication.java
│       ├── config/
│       │   └── SecurityConfig.java     # JWT filter, Spring Security, WebSocket config
│       ├── controller/
│       │   ├── AuthController.java     # POST /api/v1/auth/login
│       │   └── LogController.java      # Search, stats, ingest endpoints
│       ├── dto/
│       │   └── LogDTO.java             # Request/response objects
│       ├── kafka/
│       │   ├── LogKafkaConsumer.java   # Reads from Kafka, saves to ES, pushes WebSocket
│       │   └── LogKafkaProducer.java   # Publishes log events to Kafka topic
│       ├── model/
│       │   └── LogEntry.java           # Elasticsearch document model
│       ├── repository/
│       │   └── LogEntryRepository.java # Spring Data Elasticsearch repository
│       ├── service/
│       │   └── LogService.java         # Full-text search, stats, filtering logic
│       └── simulator/
│           └── LogSimulator.java       # Generates demo logs every 2 seconds
│
├── frontend/                           # React 17 frontend
│   └── src/
│       ├── App.js                      # Dashboard, login, all components
│       ├── store/
│       │   └── index.js                # Redux store, auth slice, logs slice
│       └── hooks/
│           └── useWebSocket.js         # WebSocket connection + Redux dispatch
│
├── docker-compose.yml                  # Kafka, Zookeeper, Elasticsearch, Kibana
├── .github/workflows/ci.yml            # GitHub Actions CI pipeline
└── README.md
```

---

## Prerequisites

- Java 11
- Maven 3.8+
- Node.js 18+
- Docker Desktop

---

## Running Locally

### Step 1 — Clone the repository

```bash
git clone https://github.com/Nikhila-inturi/logaggregator.git
cd logaggregator
```

### Step 2 — Start infrastructure with Docker

```bash
docker-compose up -d
```

This starts:

| Service | Port | Description |
|---|---|---|
| Kafka | 9092 | Message broker |
| Zookeeper | 2181 | Kafka coordination |
| Elasticsearch | 9200 | Log storage and search |
| Kibana | 5601 | ES visual explorer (optional) |

Wait about 30 seconds for all containers to be healthy.

Verify Elasticsearch is ready:
```bash
curl http://localhost:9200
```

### Step 3 — Start the backend

```bash
cd log-service
mvn spring-boot:run
```

Backend starts on: http://localhost:8080

Swagger UI: http://localhost:8080/swagger-ui.html

### Step 4 — Start the frontend

```bash
cd frontend
npm install
npm start
```

Frontend opens at: http://localhost:3000

### Step 5 — Login

```
Username: admin
Password: admin123
```

Once logged in the LogSimulator sends fake log entries every 2 seconds — the dashboard will populate immediately with logs from 6 simulated microservices across dev, staging, and prod environments.

---

## API Reference

### Authentication

**POST** `/api/v1/auth/login`

Request:
```json
{
  "username": "admin",
  "password": "admin123"
}
```

Response:
```json
{
  "token": "eyJhbGci...",
  "username": "admin",
  "expiresIn": 86400000
}
```

Include the token in all subsequent requests:
```
Authorization: Bearer eyJhbGci...
```

---

### Search Logs

**GET** `/api/v1/logs/search`

Query parameters:

| Parameter | Type | Description |
|---|---|---|
| keyword | string | Full-text search across log messages |
| serviceName | string | Filter by exact service name |
| level | string | ERROR, WARN, INFO, or DEBUG |
| environment | string | dev, staging, or prod |
| from | ISO-8601 | Start of time range |
| to | ISO-8601 | End of time range |
| page | int | Page number (default 0) |
| size | int | Results per page (default 20, max 100) |

Example:
```
GET /api/v1/logs/search?keyword=NullPointerException&level=ERROR&serviceName=order-service
```

Response:
```json
{
  "logs": [
    {
      "id": "abc123",
      "serviceName": "order-service",
      "level": "ERROR",
      "message": "NullPointerException in OrderService.processOrder()",
      "traceId": "trace-a1b2c3d4e5f6",
      "environment": "prod",
      "host": "order-service-pod-1",
      "stackTrace": "java.lang.NullPointerException...",
      "timestamp": "2026-03-01T10:23:45Z"
    }
  ],
  "totalHits": 42,
  "page": 0,
  "size": 20,
  "totalPages": 3
}
```

---

### Get Dashboard Stats

**GET** `/api/v1/logs/stats`

Response:
```json
{
  "totalLogs": 15420,
  "errorCount": 234,
  "warnCount": 891,
  "infoCount": 12800,
  "debugCount": 1495,
  "logsByService": {
    "order-service": 3200,
    "payment-service": 2800
  },
  "recentErrors": [...]
}
```

---

### Get Services

**GET** `/api/v1/logs/services`

Response:
```json
["order-service", "payment-service", "notification-service", "user-service"]
```

---

### Ingest a Log

**POST** `/api/v1/logs/ingest`

Request:
```json
{
  "serviceName": "order-service",
  "level": "ERROR",
  "message": "Payment gateway timeout after 30000ms",
  "traceId": "trace-xyz-123",
  "spanId": "span-abc-456",
  "environment": "prod",
  "host": "order-service-pod-2",
  "stackTrace": "java.net.SocketTimeoutException: Read timed out..."
}
```

This publishes the log to Kafka. The consumer picks it up, saves it to Elasticsearch, and the dashboard updates in real time.

---

### WebSocket

Connect to: `http://localhost:8080/ws` (SockJS endpoint)

Subscribe to all logs:
```
/topic/logs
```

Subscribe to errors only:
```
/topic/logs/errors
```

Each message payload:
```json
{
  "type": "NEW_LOG",
  "logEntry": { ... },
  "timestamp": "2026-03-01T10:23:45Z"
}
```

---

## Kafka Topic

| Topic | Purpose |
|---|---|
| `application-logs` | All log entries from all services |

Consumer group: `log-aggregator-group`. Three concurrent consumer threads process messages in parallel.

---

## Elasticsearch Index

Index name: `application-logs`

| Field | Type | Purpose |
|---|---|---|
| serviceName | keyword | Exact match filter |
| level | keyword | Exact match filter |
| message | text | Full-text search |
| traceId | keyword | Exact match lookup |
| environment | keyword | Exact match filter |
| host | keyword | Exact match filter |
| stackTrace | text | Full-text search |
| timestamp | date | Range queries and sorting |

`text` fields use the standard analyzer for full-text search. `keyword` fields are for exact match filtering only.

---

## CI/CD Pipeline

GitHub Actions runs on every push to `main` and `develop`:

1. **Backend job** — Java 11 setup, Maven cache, `mvn clean verify`
2. **Frontend job** — Node 20 setup, `npm install`, `npm run build`

---

## Stopping the Application

```bash
# Stop frontend — Ctrl + C
# Stop backend — Ctrl + C

# Stop Docker containers
docker-compose down

# Stop and remove all data volumes
docker-compose down -v
```

---
