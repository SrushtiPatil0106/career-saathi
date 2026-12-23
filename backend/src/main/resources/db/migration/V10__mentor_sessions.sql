-- Each account has a permanent General chat. Existing messages keep their IDs
-- and encryption contexts so an upgrade never needs to decrypt student data.
CREATE TABLE coach_session (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    encrypted_title TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT coach_session_identity UNIQUE (owner_id, id),
    CONSTRAINT coach_session_general CHECK (
        (id = owner_id AND encrypted_title IS NULL) OR
        (id <> owner_id AND encrypted_title IS NOT NULL)
    )
);
INSERT INTO coach_session(id, owner_id) SELECT id, id FROM app_user;
ALTER TABLE coach_exchange ADD COLUMN session_id UUID;
UPDATE coach_exchange SET session_id = owner_id;
ALTER TABLE coach_exchange ALTER COLUMN session_id SET NOT NULL;
ALTER TABLE coach_exchange ADD CONSTRAINT coach_exchange_session
    FOREIGN KEY (owner_id, session_id) REFERENCES coach_session(owner_id, id) ON DELETE CASCADE;
CREATE INDEX coach_exchange_thread ON coach_exchange(owner_id, session_id, created_at DESC, id DESC);
