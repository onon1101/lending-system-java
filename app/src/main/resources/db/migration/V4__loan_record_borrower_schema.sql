-- ============================================================
-- 1. 新增借閱紀錄來源
-- ============================================================

ALTER TABLE loan_records
    ADD COLUMN source VARCHAR(20)
        NOT NULL DEFAULT 'request';


-- ============================================================
-- 2. 新增借閱者引用及名稱快照
-- ============================================================

ALTER TABLE loan_records
    ADD COLUMN borrower_ref_id BIGINT;

ALTER TABLE loan_records
    ADD COLUMN borrower_name_snapshot VARCHAR(100);


-- ============================================================
-- 3. 允許未註冊借閱者
-- ============================================================

ALTER TABLE loan_records
    ALTER COLUMN borrower_id DROP NOT NULL;


-- ============================================================
-- 4. 手動借閱不需要申請時間
-- ============================================================

ALTER TABLE loan_records
    ALTER COLUMN requested_at DROP NOT NULL;


-- ============================================================
-- 5. 建立 Borrower 複合唯一約束
--    確保借閱紀錄只能引用出借者自己的 Borrower
-- ============================================================

ALTER TABLE borrowers
    ADD CONSTRAINT uq_borrowers_owner_id
        UNIQUE (owner_id, id);


-- ============================================================
-- 6. 建立借閱者 Foreign Key
-- ============================================================

ALTER TABLE loan_records
    ADD CONSTRAINT fk_loan_records_borrower_ref
        FOREIGN KEY (lender_id, borrower_ref_id)
            REFERENCES borrowers (owner_id, id)
            ON DELETE RESTRICT;


-- ============================================================
-- 7. 驗證既有資料是否可以遷移
-- ============================================================

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM loan_records AS loan
        JOIN users AS borrower
            ON borrower.id = loan.borrower_id
        WHERE loan.borrowed_at IS NOT NULL
          AND CHAR_LENGTH(TRIM(borrower.username)) = 0
    ) THEN
        RAISE EXCEPTION
            'Cannot migrate loans with blank borrower usernames.';
END IF;
END;
$$;


-- ============================================================
-- 8. 遷移既有已借出及已歸還的借閱者
--    相同出借者及系統帳號只建立一筆 Borrower
-- ============================================================

INSERT INTO borrowers (
    owner_id,
    user_id,
    display_name,
    created_at,
    updated_at
)
SELECT
    loan.lender_id,
    loan.borrower_id,
    borrower.username,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM loan_records AS loan
         JOIN users AS borrower
              ON borrower.id = loan.borrower_id
WHERE loan.borrowed_at IS NOT NULL
  AND loan.status IN ('borrowed', 'returned')
GROUP BY
    loan.lender_id,
    loan.borrower_id,
    borrower.username
    ON CONFLICT (owner_id, user_id)
DO NOTHING;


-- ============================================================
-- 9. 回填既有借閱紀錄的 Borrower 及名稱快照
-- ============================================================

UPDATE loan_records AS loan
SET
    borrower_ref_id = borrower.id,
    borrower_name_snapshot = borrower.display_name
    FROM borrowers AS borrower
WHERE borrower.owner_id = loan.lender_id
  AND borrower.user_id = loan.borrower_id
  AND loan.borrowed_at IS NOT NULL
  AND loan.status IN ('borrowed', 'returned')
  AND loan.borrower_ref_id IS NULL;


-- ============================================================
-- 10. 驗證既有資料是否已完成遷移
-- ============================================================

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM loan_records
        WHERE status IN ('borrowed', 'returned')
          AND (
              borrower_ref_id IS NULL
              OR borrower_name_snapshot IS NULL
          )
    ) THEN
        RAISE EXCEPTION
            'Borrower migration is incomplete.';
END IF;
END;
$$;


-- ============================================================
-- 11. 限制借閱紀錄來源
-- ============================================================

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_source
        CHECK (
            source IN ('request', 'manual')
            );


-- ============================================================
-- 12. 限制申請來源及帳號關係
-- ============================================================

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_source_participants
        CHECK (
            (
                source = 'request'
                    AND borrower_id IS NOT NULL
                    AND requested_at IS NOT NULL
                )
                OR
            (
                source = 'manual'
                    AND borrower_id IS NULL
                    AND borrower_ref_id IS NOT NULL
                    AND requested_at IS NULL
                    AND approved_at IS NULL
                )
            );


-- ============================================================
-- 13. 借閱者名稱快照不得為空字串
-- ============================================================

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_borrower_name
        CHECK (
            borrower_name_snapshot IS NULL
                OR CHAR_LENGTH(TRIM(borrower_name_snapshot)) > 0
            );


-- ============================================================
-- 14. Borrower 引用及名稱快照必須同時存在
-- ============================================================

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_borrower_reference
        CHECK (
            (
                borrower_ref_id IS NULL
                    AND borrower_name_snapshot IS NULL
                )
                OR
            (
                borrower_ref_id IS NOT NULL
                    AND borrower_name_snapshot IS NOT NULL
                    AND borrowed_at IS NOT NULL
                )
            );


-- ============================================================
-- 15. 替換既有狀態約束
-- ============================================================

ALTER TABLE loan_records
DROP CONSTRAINT ck_loan_records_state_fields;

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_state_fields
        CHECK (
            (
                source = 'request'
                    AND (
                    (
                        status = 'pending'
                            AND approved_at IS NULL
                            AND borrowed_at IS NULL
                            AND returned_at IS NULL
                        )
                        OR
                    (
                        status = 'approved'
                            AND approved_at IS NOT NULL
                            AND borrowed_at IS NULL
                            AND returned_at IS NULL
                        )
                        OR
                    (
                        status = 'borrowed'
                            AND approved_at IS NOT NULL
                            AND borrowed_at IS NOT NULL
                            AND returned_at IS NULL
                        )
                        OR
                    (
                        status = 'returned'
                            AND approved_at IS NOT NULL
                            AND borrowed_at IS NOT NULL
                            AND returned_at IS NOT NULL
                        )
                        OR
                    (
                        status = 'rejected'
                            AND approved_at IS NULL
                            AND borrowed_at IS NULL
                            AND returned_at IS NULL
                        )
                        OR
                    (
                        status = 'cancelled'
                            AND borrowed_at IS NULL
                            AND returned_at IS NULL
                        )
                    )
                )
                OR
            (
                source = 'manual'
                    AND (
                    (
                        status = 'borrowed'
                            AND borrowed_at IS NOT NULL
                            AND returned_at IS NULL
                        )
                        OR
                    (
                        status = 'returned'
                            AND borrowed_at IS NOT NULL
                            AND returned_at IS NOT NULL
                        )
                    )
                )
            );


-- ============================================================
-- 16. 替換時間順序約束
-- ============================================================

ALTER TABLE loan_records
DROP CONSTRAINT ck_loan_records_time_order;

ALTER TABLE loan_records
    ADD CONSTRAINT ck_loan_records_time_order
        CHECK (
            (
                approved_at IS NULL
                    OR approved_at >= requested_at
                )
                AND (
                approved_at IS NULL
                    OR borrowed_at IS NULL
                    OR borrowed_at >= approved_at
                )
                AND (
                returned_at IS NULL
                    OR returned_at >= borrowed_at
                )
                AND (
                requested_at IS NULL
                    OR closed_at IS NULL
                    OR closed_at >= requested_at
                )
                AND (
                approved_at IS NULL
                    OR closed_at IS NULL
                    OR closed_at >= approved_at
                )
                AND (
                returned_at IS NULL
                    OR closed_at = returned_at
                )
                AND updated_at >= created_at
            );


-- ============================================================
-- 17. 建立借閱者歷史查詢索引
-- ============================================================

CREATE INDEX idx_loan_records_borrower_ref_history
    ON loan_records (
                     borrower_ref_id,
                     borrowed_at DESC,
                     id DESC
        )
    WHERE borrower_ref_id IS NOT NULL;
