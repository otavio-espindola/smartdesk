CREATE TABLE categories (
    id          UUID PRIMARY KEY,
    name        VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    active      BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_categories_name UNIQUE (name)
);

CREATE TABLE sla_policies (
    id               UUID PRIMARY KEY,
    priority         VARCHAR(20) NOT NULL,
    resolution_hours INTEGER     NOT NULL,
    active           BOOLEAN     NOT NULL DEFAULT TRUE,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_sla_priority UNIQUE (priority)
);

CREATE SEQUENCE ticket_protocol_seq START WITH 1;

CREATE TABLE tickets (
    id                UUID PRIMARY KEY,
    protocol          VARCHAR(20)  NOT NULL,
    title             VARCHAR(200) NOT NULL,
    description       TEXT         NOT NULL,
    category_id       UUID REFERENCES categories (id),
    priority          VARCHAR(20)  NOT NULL,
    status            VARCHAR(30)  NOT NULL,
    requester_id      UUID         NOT NULL REFERENCES users (id),
    assignee_id       UUID REFERENCES users (id),
    sla_due_at        TIMESTAMPTZ,
    first_response_at TIMESTAMPTZ,
    resolved_at       TIMESTAMPTZ,
    closed_at         TIMESTAMPTZ,
    reopen_count      INTEGER      NOT NULL DEFAULT 0,
    version           BIGINT       NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_tickets_protocol UNIQUE (protocol)
);

CREATE INDEX idx_tickets_status_created ON tickets (status, created_at DESC);
CREATE INDEX idx_tickets_assignee_status ON tickets (assignee_id, status);
CREATE INDEX idx_tickets_requester_created ON tickets (requester_id, created_at DESC);
CREATE INDEX idx_tickets_sla_due ON tickets (sla_due_at);

CREATE TABLE ticket_messages (
    id         UUID PRIMARY KEY,
    ticket_id  UUID        NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    author_id  UUID        NOT NULL REFERENCES users (id),
    body       TEXT        NOT NULL,
    visibility VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ticket_messages_ticket_created ON ticket_messages (ticket_id, created_at);

CREATE TABLE attachments (
    id            UUID PRIMARY KEY,
    ticket_id     UUID         NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    uploaded_by   UUID         NOT NULL REFERENCES users (id),
    storage_key   VARCHAR(200) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    content_type  VARCHAR(120) NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    internal      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_attachments_ticket ON attachments (ticket_id);

CREATE TABLE ai_suggestions (
    id         UUID PRIMARY KEY,
    ticket_id  UUID        NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    kind       VARCHAR(30) NOT NULL,
    status     VARCHAR(20) NOT NULL,
    payload    TEXT        NOT NULL,
    provider   VARCHAR(40) NOT NULL,
    model      VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_at TIMESTAMPTZ,
    decided_by UUID REFERENCES users (id)
);

CREATE INDEX idx_ai_suggestions_ticket ON ai_suggestions (ticket_id, created_at DESC);

CREATE TABLE audit_log (
    id         UUID PRIMARY KEY,
    actor_id   UUID,
    actor_name VARCHAR(120),
    ticket_id  UUID,
    action     VARCHAR(60) NOT NULL,
    details    TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_ticket_created ON audit_log (ticket_id, created_at);
CREATE INDEX idx_audit_action_created ON audit_log (action, created_at DESC);

CREATE FUNCTION audit_log_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_log_append_only
    BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION audit_log_append_only();
