-- Enable pgvector extension for semantic search
CREATE EXTENSION IF NOT EXISTS vector;

-- Episodic memory: append-only interaction history per session
CREATE TABLE IF NOT EXISTS episodic_memory (
    id              VARCHAR(36) PRIMARY KEY,
    session_id      VARCHAR(255) NOT NULL,
    event_type      VARCHAR(255) NOT NULL,
    content         TEXT NOT NULL,
    timestamp       TIMESTAMPTZ NOT NULL,
    sequence_number BIGINT NOT NULL,
    metadata        JSONB DEFAULT '{}'::jsonb
);

CREATE INDEX idx_episodic_session_id ON episodic_memory (session_id);
CREATE INDEX idx_episodic_timestamp ON episodic_memory (timestamp);

-- Semantic memory: long-term retrieval via vector similarity (pgvector)
CREATE TABLE IF NOT EXISTS semantic_memory (
    id              VARCHAR(36) PRIMARY KEY,
    session_id      VARCHAR(255) NOT NULL,
    content         TEXT NOT NULL,
    timestamp       TIMESTAMPTZ NOT NULL,
    metadata        JSONB DEFAULT '{}'::jsonb,
    embedding       VECTOR(64)
);

CREATE INDEX idx_semantic_session_id ON semantic_memory (session_id);
CREATE INDEX idx_semantic_timestamp ON semantic_memory (timestamp);