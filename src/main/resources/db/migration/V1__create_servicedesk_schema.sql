CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    mobile_number VARCHAR(255) NOT NULL,
    company_name VARCHAR(255),
    department VARCHAR(255),
    password VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    reset_token VARCHAR(255),
    reset_token_expires_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS tickets (
    id UUID PRIMARY KEY,
    ticket_number VARCHAR(255) NOT NULL UNIQUE,
    subject VARCHAR(255) NOT NULL,
    description VARCHAR(4000) NOT NULL,
    section VARCHAR(255) NOT NULL,
    affected_user VARCHAR(255),
    reporting_user VARCHAR(255),
    contact_detail VARCHAR(255),
    ticket_type VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    priority VARCHAR(255),
    expected_resolution_date TIMESTAMP,
    assigned_manager_name VARCHAR(255),
    assigned_manager_contact VARCHAR(255),
    assigned_team VARCHAR(255),
    internal_remarks VARCHAR(4000),
    resolution_message VARCHAR(4000),
    created_by_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS ticket_attachments (
    id UUID PRIMARY KEY,
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(255) NOT NULL,
    ticket_id UUID NOT NULL REFERENCES tickets(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS ticket_history (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL REFERENCES tickets(id) ON DELETE CASCADE,
    status VARCHAR(40) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    actor_email VARCHAR(255),
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS ticket_assignments (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL REFERENCES tickets(id) ON DELETE CASCADE,
    manager_name VARCHAR(255),
    manager_contact VARCHAR(255),
    team_name VARCHAR(255),
    assigned_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY,
    recipient_id UUID NOT NULL REFERENCES users(id),
    message VARCHAR(255) NOT NULL,
    ticket_id UUID,
    unread BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_ticket_number ON tickets(ticket_number);
CREATE INDEX IF NOT EXISTS idx_ticket_status ON tickets(status);
CREATE INDEX IF NOT EXISTS idx_ticket_created_by ON tickets(created_by_id);
CREATE INDEX IF NOT EXISTS idx_ticket_created_at ON tickets(created_at);
CREATE INDEX IF NOT EXISTS idx_attachment_ticket ON ticket_attachments(ticket_id);
CREATE INDEX IF NOT EXISTS idx_history_ticket_changed ON ticket_history(ticket_id, changed_at);
CREATE INDEX IF NOT EXISTS idx_assignment_ticket ON ticket_assignments(ticket_id);
CREATE INDEX IF NOT EXISTS idx_notification_recipient_unread ON notifications(recipient_id, unread);
