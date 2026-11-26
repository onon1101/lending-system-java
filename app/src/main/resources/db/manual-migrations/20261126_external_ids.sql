-- Run after 20261011_item_media.sql and before starting the API with external IDs.
BEGIN;

ALTER TABLE idempotency_records
    ADD COLUMN actor_numeric_id BIGINT;

UPDATE idempotency_records AS request
SET actor_numeric_id = actor.id
FROM users AS actor
WHERE request.actor_id = actor.public_id;

-- Preserve completed item creation requests so retries cannot create a second item.
UPDATE idempotency_records AS request
SET response_body = jsonb_set(request.response_body, '{itemId}', to_jsonb(item.id))
FROM items AS item
WHERE request.operation = 'item.create'
  AND request.status = 'completed'
  AND request.response_body ->> 'itemId' = item.public_id::text;

ALTER TABLE idempotency_records
    ALTER COLUMN actor_numeric_id SET NOT NULL,
    DROP COLUMN actor_id;
ALTER TABLE idempotency_records RENAME COLUMN actor_numeric_id TO actor_id;
ALTER TABLE idempotency_records
    ADD CONSTRAINT fk_idempotency_records_actor
        FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_idempotency_request UNIQUE (actor_id, operation, idempotency_key);

ALTER TABLE users DROP COLUMN public_id;
ALTER TABLE items DROP COLUMN public_id;
ALTER TABLE item_media DROP COLUMN public_id;
ALTER TABLE loan_records DROP COLUMN public_id;
ALTER TABLE loan_media DROP COLUMN public_id;

COMMIT;
