ALTER TABLE app_item.items ADD COLUMN sold_at TIMESTAMP WITH TIME ZONE;
UPDATE app_item.items SET sold_at = updated_at WHERE status = 'sold';
