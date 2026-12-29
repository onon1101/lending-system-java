ALTER TABLE app_item.items DROP CONSTRAINT ck_items_status;
ALTER TABLE app_item.items ADD CONSTRAINT ck_items_status
    CHECK (status IN ('available', 'unavailable', 'borrowed', 'archived', 'sold'));
