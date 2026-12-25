CREATE TABLE psp_events (
    id          VARCHAR(255) PRIMARY KEY,
    type        VARCHAR(30)  NOT NULL,
    payment_id  VARCHAR(64),
    result      VARCHAR(40)  NOT NULL,
    received_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

ALTER TABLE payments ADD COLUMN correlation_id VARCHAR(255);
