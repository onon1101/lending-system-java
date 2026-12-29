ALTER TABLE app_item.items
    ADD COLUMN purchase_currency VARCHAR(3),
    ADD COLUMN purchase_price DECIMAL(10, 2),
    ADD COLUMN quantity INT NOT NULL DEFAULT 1,
    ADD COLUMN is_adult BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN material VARCHAR(255),
    ADD COLUMN author VARCHAR(255),
    ADD COLUMN circle VARCHAR(255);
