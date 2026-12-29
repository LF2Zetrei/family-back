CREATE TABLE family_user (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id UUID NOT NULL REFERENCES family(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE (family_id, user_id)
);

CREATE INDEX idx_family_user_user_id ON family_user (user_id);