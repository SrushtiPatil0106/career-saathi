-- Only catalogue skill names and checklist metadata survive the analysis.
-- Deleting the comparison or its owner also removes these rows.
CREATE TABLE job_preparation (
    analysis_id UUID NOT NULL,
    position_no INTEGER NOT NULL CHECK (position_no > 0),
    skill_name VARCHAR(100) NOT NULL,
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('Required', 'Preferred', 'Confirm relevance')),
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (analysis_id, position_no),
    UNIQUE (analysis_id, skill_name),
    FOREIGN KEY (analysis_id, skill_name)
        REFERENCES placement_skill (analysis_id, skill_name) ON DELETE CASCADE
);
