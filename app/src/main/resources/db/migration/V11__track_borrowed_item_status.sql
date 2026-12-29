ALTER TABLE app_item.items
    ADD COLUMN status_before_borrow VARCHAR(20);

ALTER TABLE app_item.items DROP CONSTRAINT ck_items_status;
ALTER TABLE app_item.items
    ADD CONSTRAINT ck_items_status
        CHECK (status IN ('available', 'unavailable', 'borrowed', 'archived'));
ALTER TABLE app_item.items
    ADD CONSTRAINT ck_items_status_before_borrow
        CHECK (status_before_borrow IS NULL
            OR status_before_borrow IN ('available', 'unavailable'));

-- Reconcile existing outstanding loans without overwriting their original availability.
UPDATE app_item.items AS item
SET status_before_borrow = item.status,
    status = 'borrowed',
    updated_at = GREATEST(item.updated_at, CURRENT_TIMESTAMP)
WHERE item.status IN ('available', 'unavailable')
    AND EXISTS (
        SELECT 1 FROM app_order.loan_records AS loan
        WHERE loan.item_id = item.id
            AND loan.status = 'borrowed'
            AND loan.returned_at IS NULL
    );
