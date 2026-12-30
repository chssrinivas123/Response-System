CREATE TABLE customers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    external_id VARCHAR(100),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    email VARCHAR(255),
    phone VARCHAR(50),
    whatsapp_number VARCHAR(50),
    status VARCHAR(30) NOT NULL,
    preferred_channel VARCHAR(30),
    tags VARCHAR(500),
    notes TEXT,
    consent_given BOOLEAN NOT NULL DEFAULT FALSE,
    consent_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_customers_external_id (external_id),
    UNIQUE KEY uk_customers_email (email),
    UNIQUE KEY uk_customers_phone (phone)
);

CREATE TABLE campaigns (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL,
    channel VARCHAR(30) NOT NULL,
    scheduled_at TIMESTAMP NULL,
    ai_prompt_template TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE communications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    campaign_id BIGINT,
    channel VARCHAR(30) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    destination VARCHAR(255) NOT NULL,
    subject VARCHAR(255),
    content TEXT,
    provider_message_id VARCHAR(255),
    error_message TEXT,
    attempt_count INT NOT NULL DEFAULT 0,
    scheduled_at TIMESTAMP NULL,
    sent_at TIMESTAMP NULL,
    delivered_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_communications_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT fk_communications_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns(id)
);

CREATE TABLE import_jobs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    total_records INT NOT NULL DEFAULT 0,
    imported_records INT NOT NULL DEFAULT 0,
    failed_records INT NOT NULL DEFAULT 0,
    error_summary TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE ai_analysis (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    communication_id BIGINT,
    model_name VARCHAR(100),
    request_payload TEXT,
    response_payload TEXT,
    requirement_summary TEXT,
    suggested_channel VARCHAR(30),
    confidence_score DECIMAL(5,4),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ai_analysis_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT fk_ai_analysis_communication FOREIGN KEY (communication_id) REFERENCES communications(id)
);
