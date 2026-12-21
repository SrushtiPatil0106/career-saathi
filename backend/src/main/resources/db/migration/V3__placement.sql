-- Store only the comparison summary. Never persist raw files, extracted
-- text, job descriptions, contact details or model output here.
CREATE TABLE placement_analysis (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    kind VARCHAR(8) NOT NULL CHECK (kind IN ('resume', 'job')),
    career VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    consent_at TIMESTAMP WITH TIME ZONE,
    notice_version VARCHAR(50),
    provider VARCHAR(20),
    CHECK ((consent_at IS NULL AND notice_version IS NULL AND provider IS NULL)
        OR (consent_at IS NOT NULL AND notice_version IS NOT NULL AND provider IS NOT NULL))
);
CREATE INDEX ix_analysis_history ON placement_analysis (user_id, kind, created_at DESC);

CREATE TABLE placement_skill (
    analysis_id UUID NOT NULL REFERENCES placement_analysis(id) ON DELETE CASCADE,
    skill_name VARCHAR(100) NOT NULL,
    status VARCHAR(10) NOT NULL CHECK (status IN ('found', 'gap')),
    PRIMARY KEY (analysis_id, skill_name)
);

CREATE TABLE project_recommendation (
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    project_key VARCHAR(64) NOT NULL,
    title VARCHAR(160) NOT NULL,
    brief TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, project_key)
);
