CREATE EXTENSION IF NOT EXISTS vector;
CREATE TABLE users (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(), email varchar(320) NOT NULL UNIQUE,
  password_hash varchar(100) NOT NULL, enabled boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE roles (id bigserial PRIMARY KEY, name varchar(32) NOT NULL UNIQUE);
INSERT INTO roles(name) VALUES ('ADMIN'),('ENGINEER'),('VIEWER');
CREATE TABLE user_roles (
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role_id bigint NOT NULL REFERENCES roles(id),
  PRIMARY KEY(user_id, role_id)
);
CREATE TABLE refresh_tokens (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(), user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash varchar(100) NOT NULL, expires_at timestamptz NOT NULL, revoked_at timestamptz
);
CREATE INDEX idx_refresh_user ON refresh_tokens(user_id);
CREATE TABLE incidents (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(), title varchar(200) NOT NULL,
  description text NOT NULL, severity varchar(16) NOT NULL CHECK (severity IN ('SEV1','SEV2','SEV3','SEV4')),
  status varchar(24) NOT NULL CHECK (status IN ('OPEN','INVESTIGATING','MITIGATED','RESOLVED')),
  service_name varchar(120) NOT NULL, created_by varchar(320) NOT NULL,
  assigned_to varchar(320), created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_incidents_status_created ON incidents(status, created_at DESC);
CREATE INDEX idx_incidents_service ON incidents(service_name);
CREATE TABLE outbox_events (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(), aggregate_type varchar(80) NOT NULL,
  aggregate_id uuid NOT NULL, event_type varchar(120) NOT NULL, payload jsonb NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(), published_at timestamptz
);
CREATE INDEX idx_outbox_pending ON outbox_events(created_at) WHERE published_at IS NULL;
CREATE TABLE processed_events (event_id uuid PRIMARY KEY, processed_at timestamptz NOT NULL DEFAULT now());
CREATE TABLE documents (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(), filename varchar(512) NOT NULL,
  content_type varchar(128) NOT NULL, checksum char(64) NOT NULL UNIQUE,
  uploaded_by varchar(320) NOT NULL, created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE document_chunks (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(), document_id uuid NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
  chunk_index integer NOT NULL, content text NOT NULL, embedding vector(1536) NOT NULL,
  metadata jsonb NOT NULL DEFAULT '{}', UNIQUE(document_id, chunk_index)
);
CREATE INDEX idx_chunks_embedding ON document_chunks USING hnsw (embedding vector_cosine_ops);
