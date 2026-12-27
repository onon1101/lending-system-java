-- 補齊 V4 過渡期間借出的紀錄，保留現有自訂名稱及歷史快照。
INSERT INTO borrowers (owner_id, user_id, display_name)
SELECT DISTINCT loan.lender_id, loan.borrower_id, account.username
FROM loan_records AS loan
JOIN users AS account ON account.id = loan.borrower_id
WHERE loan.source = 'request'
  AND loan.status IN ('borrowed', 'returned')
  AND loan.borrower_ref_id IS NULL
ON CONFLICT (owner_id, user_id) DO NOTHING;

UPDATE loan_records AS loan
SET borrower_ref_id = borrower.id,
    borrower_name_snapshot = borrower.display_name
FROM borrowers AS borrower
WHERE loan.source = 'request'
  AND loan.status IN ('borrowed', 'returned')
  AND loan.borrower_ref_id IS NULL
  AND borrower.owner_id = loan.lender_id
  AND borrower.user_id = loan.borrower_id;

-- 新增約束時同步驗證既有資料。
ALTER TABLE borrowers
    ADD CONSTRAINT uq_borrowers_owner_id_user
        UNIQUE (owner_id, id, user_id);

ALTER TABLE loan_records
    DROP CONSTRAINT ck_loan_records_borrower_reference,
    ADD CONSTRAINT ck_loan_records_borrower_required
        CHECK (
            (status IN ('borrowed', 'returned')
                AND borrower_ref_id IS NOT NULL
                AND borrower_name_snapshot IS NOT NULL)
            OR
            (status IN ('pending', 'approved', 'rejected', 'cancelled')
                AND borrower_ref_id IS NULL
                AND borrower_name_snapshot IS NULL)
        ),
    ADD CONSTRAINT fk_loan_records_borrower_account
        FOREIGN KEY (lender_id, borrower_ref_id, borrower_id)
        REFERENCES borrowers (owner_id, id, user_id)
        ON DELETE RESTRICT;
