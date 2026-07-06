DROP INDEX IF EXISTS uq_borrowings_active_asset_per_borrower;

ALTER TABLE assets
    DROP CONSTRAINT IF EXISTS chk_assets_total_quantity_positive;

ALTER TABLE assets
    ADD CONSTRAINT chk_assets_total_quantity_non_negative CHECK (total_quantity >= 0);

CREATE UNIQUE INDEX uq_borrowings_active_asset_per_borrower
    ON borrowings(asset_id, borrower_id)
    WHERE request_status = 'PENDING'
       OR (
            request_status = 'APPROVED'
            AND borrowing_status IN ('BORROWED', 'RETURN_REQUESTED', 'OVERDUE')
       );

CREATE INDEX IF NOT EXISTS idx_borrowings_created_at
    ON borrowings(created_at DESC);

CREATE INDEX IF NOT EXISTS idx_borrowings_active_asset
    ON borrowings(asset_id)
    WHERE request_status = 'PENDING'
       OR (
            request_status = 'APPROVED'
            AND borrowing_status IN ('BORROWED', 'RETURN_REQUESTED', 'OVERDUE')
       );

CREATE INDEX IF NOT EXISTS idx_borrowings_overdue_candidates
    ON borrowings(due_date)
    WHERE request_status = 'APPROVED'
      AND borrowing_status = 'BORROWED';

CREATE INDEX IF NOT EXISTS idx_return_requests_pending_borrowing_lookup
    ON return_requests(borrowing_id)
    WHERE status = 'PENDING';
