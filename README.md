# Engineering Intelligence Platform

An internal engineering platform starter with incident management, asynchronous Kafka events, PostgreSQL persistence, Redis caching, document retrieval, and evidence-grounded troubleshooting.

## Architecture

```mermaid
flowchart LR
  UI[React + MUI] -->|JWT REST| API[Spring Boot API]
  API --> AUTH[Auth / Incident / RAG / AI modules]
  API --> PG[(PostgreSQL + pgvector)]
  API --> REDIS[(Redis cache)]
  API --> K[(Kafka)] --> WORKER[Event consumer]
  API --> LLM[OpenAI-compatible model]
  PROM[Prometheus] -->|scrape| API
  GRAF[Grafana] --> PROM
```

The API owns domain transactions. Incident events are published after persistence using a transactional outbox; consumers are idempotent. The troubleshooting flow requires retrieved document passages and returns an explicit abstention when retrieval has no usable evidence. Diagnostic tools are read-only and require authenticated authorization.

## Database model

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : grants
  users ||--o{ incidents : creates
  incidents ||--o{ outbox_events : emits
  documents ||--o{ document_chunks : contains
  users { uuid id PK; string email UK; string password_hash; boolean enabled }
  roles { bigint id PK; string name UK }
  user_roles { uuid user_id FK; bigint role_id FK }
  incidents { uuid id PK; string title; text description; string severity; string status; string service_name; uuid created_by FK; string assigned_to; timestamptz created_at; timestamptz updated_at }
  outbox_events { uuid id PK; string aggregate_type; uuid aggregate_id; string event_type; jsonb payload; timestamptz created_at; timestamptz published_at }
  documents { uuid id PK; string filename; string content_type; string checksum UK; uuid uploaded_by FK; timestamptz created_at }
  document_chunks { uuid id PK; uuid document_id FK; int chunk_index; text content; vector embedding; jsonb metadata }
```

## Run locally

1. Copy `.env.example` to `.env` and set `JWT_SECRET` (at least 32 bytes) and `OPENAI_API_KEY` to enable model calls.
2. Run `docker compose up --build -d`.
3. Frontend: `http://localhost:5173`; API docs: `http://localhost:8080/swagger-ui.html`; health: `http://localhost:8080/actuator/health`.

Registration creates an ENGINEER account; ADMIN assignment is an operator action. No default credentials are seeded. API access tokens last 15 minutes; rotating opaque refresh tokens last 30 days. Set `SPRING_PROFILES_ACTIVE=dev` only for local development. See [docs/architecture.md](docs/architecture.md) and [docs/security.md](docs/security.md).

## Scope and production operations

This repository provides the runnable foundation and core flows. Before production deployment, provision secrets and TLS, configure an identity lifecycle and key rotation, set retention/backup policies, tune model and vector retrieval against your corpus, and run load/security reviews. Kubernetes examples deliberately use external PostgreSQL and Redis services; they do not embed stateful databases in the app release.
