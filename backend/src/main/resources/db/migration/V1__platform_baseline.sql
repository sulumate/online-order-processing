CREATE TABLE platform_metadata (
    id BIGINT PRIMARY KEY,
    schema_version VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO platform_metadata (id, schema_version) VALUES (1, '2.0.0');

