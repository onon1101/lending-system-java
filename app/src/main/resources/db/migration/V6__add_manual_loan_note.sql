-- ============================================================
-- V6 - Manual Loan Note
-- ============================================================

-- ============================================================
-- 1. 新增手動借閱備註
-- ============================================================

ALTER TABLE loan_records
    ADD COLUMN manual_note VARCHAR(2000)
        NOT NULL DEFAULT '';


-- ============================================================
-- 2. 限制只有手動借閱可以保存手動備註
-- ============================================================

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_manual_note
        CHECK (
            source = 'manual'
                OR manual_note = ''
            );


-- ============================================================
-- 3. 加速物品歷史借閱時間查詢
-- ============================================================

CREATE INDEX idx_loan_records_item_returned_at
    ON loan_records (
                     item_id,
                     returned_at DESC
        )
    WHERE status = 'returned';
