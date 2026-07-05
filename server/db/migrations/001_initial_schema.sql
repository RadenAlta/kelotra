CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TYPE user_role AS ENUM ('ADMIN', 'MEMBER');
CREATE TYPE asset_condition AS ENUM ('GOOD', 'DAMAGED', 'LOST');
CREATE TYPE borrow_request_status AS ENUM ('PENDING', 'APPROVED', 'REJECTED');
CREATE TYPE borrowing_status AS ENUM ('BORROWED', 'RETURN_REQUESTED', 'RETURNED', 'OVERDUE');
CREATE TYPE return_request_status AS ENUM ('PENDING', 'VERIFIED', 'REJECTED');
CREATE TYPE notification_type AS ENUM (
    'BORROWING_REQUESTED',
    'BORROWING_APPROVED',
    'BORROWING_REJECTED',
    'RETURN_REQUESTED',
    'RETURN_VERIFIED',
    'DUE_SOON',
    'SYSTEM'
);
CREATE TYPE activity_type AS ENUM (
    'ASSET_CREATED',
    'ASSET_UPDATED',
    'ASSET_DELETED',
    'CATEGORY_CREATED',
    'CATEGORY_UPDATED',
    'CATEGORY_DELETED',
    'BORROWING_REQUESTED',
    'BORROWING_APPROVED',
    'BORROWING_REJECTED',
    'RETURN_REQUESTED',
    'RETURN_VERIFIED',
    'ASSET_FLAGGED'
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(160) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash TEXT,
    role user_role NOT NULL,
    unit VARCHAR(160),
    contact VARCHAR(80),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ
);

CREATE TABLE asset_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    icon_name VARCHAR(80) NOT NULL DEFAULT 'category',
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    updated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX uq_asset_categories_active_name
    ON asset_categories (lower(name))
    WHERE deleted_at IS NULL;

CREATE TABLE assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_code VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(180) NOT NULL,
    category_id UUID NOT NULL REFERENCES asset_categories(id) ON DELETE RESTRICT,
    total_quantity INTEGER NOT NULL,
    available_quantity INTEGER NOT NULL,
    condition asset_condition NOT NULL DEFAULT 'GOOD',
    location VARCHAR(180) NOT NULL DEFAULT '',
    description TEXT NOT NULL DEFAULT '',
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    updated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,
    CONSTRAINT chk_assets_total_quantity_positive CHECK (total_quantity > 0),
    CONSTRAINT chk_assets_available_quantity_range CHECK (
        available_quantity >= 0 AND available_quantity <= total_quantity
    )
);

CREATE INDEX idx_assets_category_id ON assets(category_id);
CREATE INDEX idx_assets_condition ON assets(condition);
CREATE INDEX idx_assets_deleted_at ON assets(deleted_at);

CREATE TABLE borrowings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_id UUID NOT NULL REFERENCES assets(id) ON DELETE RESTRICT,
    borrower_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    borrower_name_snapshot VARCHAR(160) NOT NULL,
    borrower_contact_snapshot VARCHAR(80) NOT NULL,
    event_name VARCHAR(180) NOT NULL,
    quantity INTEGER NOT NULL,
    borrow_date DATE NOT NULL,
    due_date DATE NOT NULL,
    request_status borrow_request_status NOT NULL DEFAULT 'PENDING',
    borrowing_status borrowing_status NOT NULL DEFAULT 'BORROWED',
    notes TEXT NOT NULL DEFAULT '',
    rejection_reason TEXT,
    approved_by UUID REFERENCES users(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    rejected_by UUID REFERENCES users(id) ON DELETE SET NULL,
    rejected_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_borrowings_quantity_positive CHECK (quantity > 0),
    CONSTRAINT chk_borrowings_due_after_borrow CHECK (due_date >= borrow_date)
);

CREATE INDEX idx_borrowings_asset_id ON borrowings(asset_id);
CREATE INDEX idx_borrowings_borrower_id ON borrowings(borrower_id);
CREATE INDEX idx_borrowings_request_status ON borrowings(request_status);
CREATE INDEX idx_borrowings_borrowing_status ON borrowings(borrowing_status);
CREATE INDEX idx_borrowings_due_date ON borrowings(due_date);
CREATE UNIQUE INDEX uq_borrowings_active_asset_per_borrower
    ON borrowings(asset_id, borrower_id)
    WHERE request_status IN ('PENDING', 'APPROVED')
      AND borrowing_status IN ('BORROWED', 'RETURN_REQUESTED', 'OVERDUE');

CREATE TABLE return_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    borrowing_id UUID NOT NULL REFERENCES borrowings(id) ON DELETE RESTRICT,
    requested_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    return_date DATE NOT NULL,
    returned_quantity INTEGER NOT NULL,
    return_condition asset_condition NOT NULL DEFAULT 'GOOD',
    notes TEXT NOT NULL DEFAULT '',
    status return_request_status NOT NULL DEFAULT 'PENDING',
    verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    verified_at TIMESTAMPTZ,
    accepted_quantity INTEGER,
    final_condition asset_condition,
    verification_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_return_requests_returned_quantity_positive CHECK (returned_quantity > 0),
    CONSTRAINT chk_return_requests_accepted_quantity_positive CHECK (
        accepted_quantity IS NULL OR accepted_quantity > 0
    )
);

CREATE INDEX idx_return_requests_borrowing_id ON return_requests(borrowing_id);
CREATE INDEX idx_return_requests_requested_by ON return_requests(requested_by);
CREATE INDEX idx_return_requests_status ON return_requests(status);
CREATE UNIQUE INDEX uq_return_requests_pending_borrowing
    ON return_requests(borrowing_id)
    WHERE status = 'PENDING';

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type notification_type NOT NULL DEFAULT 'SYSTEM',
    title VARCHAR(160) NOT NULL,
    message TEXT NOT NULL,
    related_asset_id UUID REFERENCES assets(id) ON DELETE SET NULL,
    related_borrowing_id UUID REFERENCES borrowings(id) ON DELETE SET NULL,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_id ON notifications(user_id);
CREATE INDEX idx_notifications_read_at ON notifications(read_at);
CREATE INDEX idx_notifications_created_at ON notifications(created_at DESC);

CREATE TABLE activity_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    type activity_type NOT NULL,
    description TEXT NOT NULL,
    related_asset_id UUID REFERENCES assets(id) ON DELETE SET NULL,
    related_borrowing_id UUID REFERENCES borrowings(id) ON DELETE SET NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_activity_logs_actor_user_id ON activity_logs(actor_user_id);
CREATE INDEX idx_activity_logs_type ON activity_logs(type);
CREATE INDEX idx_activity_logs_related_asset_id ON activity_logs(related_asset_id);
CREATE INDEX idx_activity_logs_related_borrowing_id ON activity_logs(related_borrowing_id);
CREATE INDEX idx_activity_logs_created_at ON activity_logs(created_at DESC);
