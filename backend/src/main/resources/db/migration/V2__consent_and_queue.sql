CREATE TABLE consent_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    consent_given BOOLEAN NOT NULL,
    action VARCHAR(30) NOT NULL,
    reason VARCHAR(500),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_consent_history_customer FOREIGN KEY (customer_id) REFERENCES customers(id)
);

CREATE INDEX idx_communications_queue ON communications(status, scheduled_at, id);
