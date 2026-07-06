ALTER TABLE borrowings
    ALTER COLUMN borrowing_status DROP NOT NULL,
    ALTER COLUMN borrowing_status DROP DEFAULT;

COMMENT ON COLUMN borrowings.borrowing_status IS
    'Nullable pada lifecycle MVP: null saat request PENDING atau REJECTED; BORROWED/RETURN_REQUESTED/RETURNED/OVERDUE setelah APPROVED.';

COMMENT ON TABLE return_requests IS
    'MVP Phase 2B tidak mendukung pengembalian parsial. returned_quantity dan accepted_quantity harus sama dengan borrowings.quantity melalui validasi service.';
