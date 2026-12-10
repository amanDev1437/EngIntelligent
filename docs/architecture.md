# Architecture and implementation plan

## Boundaries

- `auth`: registration, login, roles, access/refresh credentials.
- `incidents`: incident lifecycle and domain validation.
- `events`: outbox and Kafka publication/consumption.
- `rag`: safe file ingestion, chunk persistence and similarity retrieval.
- `assistant`: retrieval-gated grounded answer generation.
- `diagnostics`: authorized, read-only tool endpoints with audit events.
- `common`: API errors, correlation IDs and shared configuration.

Controllers translate HTTP; application services coordinate use cases; repositories isolate persistence; domain types hold invariants. External calls have bounded timeouts and failures do not silently fabricate results. Database migrations are the schema source of truth.

## Event flow

Incident mutation and outbox insert share a PostgreSQL transaction. A scheduled publisher sends pending records to Kafka and marks them published only after broker acknowledgment. Consumers use event IDs for deduplication; failures retry with bounded backoff and then route to a dead-letter topic. This avoids relying on a dual-write between the database and broker.

## RAG and abstention

Upload accepts PDF, DOCX, and plain text with limits and content validation. Extracted text is chunked with overlap; embeddings and source metadata are persisted in pgvector. The assistant refuses to call the model when no relevant passages are returned. It supplies only retrieved passages as context, asks for cited sources, and validates structured output. Similarity thresholds and corpus quality require deployment-specific evaluation.

## Delivery sequence

1. Architecture, schema and app skeleton.
2. Identity and role-protected incident CRUD.
3. Outbox, Kafka, cache and migrations.
4. Document ingestion and vector retrieval.
5. Retrieval-gated assistant and read-only diagnostics.
6. UI, observability, containers, Kubernetes and CI.
