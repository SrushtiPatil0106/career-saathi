CREATE TABLE coach_interview (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    career VARCHAR(100) NOT NULL,
    interview_type VARCHAR(20) NOT NULL CHECK(interview_type IN ('Technical', 'HR', 'Résumé', 'Project')),
    encrypted_questions TEXT NOT NULL
);
CREATE INDEX coach_interview_history ON coach_interview(owner_id,created_at DESC);

CREATE TABLE coach_turn (
    interview_id UUID NOT NULL REFERENCES coach_interview(id) ON DELETE CASCADE,
    turn_no INTEGER NOT NULL CHECK(turn_no BETWEEN 1 AND 3),
    points INTEGER NOT NULL CHECK(points BETWEEN 0 AND 4),
    encrypted_result TEXT NOT NULL,
    answered_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    opted_in BOOLEAN NOT NULL,
    PRIMARY KEY(interview_id,turn_no)
);

CREATE TABLE coach_exchange (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    encrypted_exchange TEXT NOT NULL,
    opted_in BOOLEAN NOT NULL
);
CREATE INDEX coach_exchange_history ON coach_exchange(owner_id,created_at DESC);
