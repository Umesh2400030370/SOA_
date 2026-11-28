-- ============================================================================
-- V1__initial_schema.sql (incident-service)
-- Emergency Incident Response & Rescue Resource Allocation System
-- ============================================================================

-- Incidents Table
CREATE TABLE IF NOT EXISTS incidents (
    incident_id BIGSERIAL PRIMARY KEY,
    location VARCHAR(255) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    severity VARCHAR(50) NOT NULL,
    priority VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    resolved_at TIMESTAMP WITHOUT TIME ZONE,
    closed_at TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT chk_incident_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_incident_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_incident_status CHECK (status IN ('REPORTED', 'VERIFIED', 'ACTIVE', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'DISPATCHED'))
);

-- Indexes for Incidents
CREATE INDEX IF NOT EXISTS idx_incidents_status ON incidents (status);
CREATE INDEX IF NOT EXISTS idx_incidents_severity ON incidents (severity);
CREATE INDEX IF NOT EXISTS idx_incidents_priority ON incidents (priority);
CREATE INDEX IF NOT EXISTS idx_incidents_location ON incidents (location);
CREATE INDEX IF NOT EXISTS idx_incidents_created_at ON incidents (created_at);

-- Incident History Table
CREATE TABLE IF NOT EXISTS incident_history (
    id BIGSERIAL PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    old_status VARCHAR(50),
    new_status VARCHAR(50) NOT NULL,
    changed_by VARCHAR(255),
    changed_at TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Indexes for Incident History
CREATE INDEX IF NOT EXISTS idx_incident_history_incident_id ON incident_history (incident_id);
CREATE INDEX IF NOT EXISTS idx_incident_history_changed_at ON incident_history (changed_at);
