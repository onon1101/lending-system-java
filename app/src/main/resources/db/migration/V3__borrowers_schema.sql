CREATE TABLE borrowers
(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    user_id BIGINT,
    display_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_borrowers_owner
        FOREIGN KEY (owner_id)
        REFERENCES users (id),

    CONSTRAINT fk_borrowers_user
        FOREIGN KEY (user_id)
        REFERENCES users (id),

    CONSTRAINT ck_borrowers_display_name
        CHECK (CHAR_LENGTH(TRIM(display_name)) > 0),

    CONSTRAINT ck_borrowers_not_self
        CHECK (owner_id <> user_id),

    CONSTRAINT uq_borrowers_owner_user
        UNIQUE (owner_id, user_id)
)

CREATE INDEX idx_borrowers_owner_created_at
    ON borrowers(owner_id, created_at DESC, id DESC);
