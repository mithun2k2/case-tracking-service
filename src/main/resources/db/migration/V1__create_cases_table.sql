-- V1__create_cases_table.sql
-- Flyway runs this automatically on startup if not already applied.
-- NEVER modify a migration once merged — create a new V2__ file instead.

CREATE TABLE IF NOT EXISTS cases (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_reference  VARCHAR(20)  NOT NULL UNIQUE,
    title           VARCHAR(200) NOT NULL,
    applicant_name  VARCHAR(100) NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    case_type       VARCHAR(30)  NOT NULL,
    assigned_judge  VARCHAR(100),
    hearing_date    TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    version         BIGINT       NOT NULL DEFAULT 0  -- optimistic locking
);

-- Indexes for common query patterns
CREATE INDEX idx_cases_status      ON cases(status);
CREATE INDEX idx_cases_case_type   ON cases(case_type);
CREATE INDEX idx_cases_created_at  ON cases(created_at DESC);
CREATE INDEX idx_cases_ref         ON cases(case_reference);

COMMENT ON TABLE cases IS 'Core case records for the HMCTS case tracking service';
COMMENT ON COLUMN cases.version IS 'Optimistic locking version — incremented on each update';
