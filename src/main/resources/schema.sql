CREATE TABLE event_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NULL
);

CREATE TABLE `event` (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    category_id BIGINT NOT NULL,
    event_date DATETIME NOT NULL,
    capacity INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NULL,
    CONSTRAINT fk_event_category
        FOREIGN KEY (category_id) REFERENCES event_category(id),
    INDEX idx_event_category_id (category_id),
    INDEX idx_event_status (status),
    INDEX idx_event_date (event_date),
    INDEX idx_event_is_active (is_active)
);

CREATE TABLE participant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(50),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NULL,
    INDEX idx_participant_email (email),
    INDEX idx_participant_is_active (is_active)
);

CREATE TABLE event_registration (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    participant_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NULL,
    CONSTRAINT fk_registration_event
        FOREIGN KEY (event_id) REFERENCES `event`(id),
    CONSTRAINT fk_registration_participant
        FOREIGN KEY (participant_id) REFERENCES participant(id),
    CONSTRAINT uq_event_participant
        UNIQUE (event_id, participant_id),
    INDEX idx_registration_event_id (event_id),
    INDEX idx_registration_participant_id (participant_id),
    INDEX idx_registration_status (status)
);

CREATE TABLE registration_status_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    registration_id BIGINT NOT NULL,
    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_status_history_registration
        FOREIGN KEY (registration_id) REFERENCES event_registration(id),
    INDEX idx_status_history_registration_id (registration_id)
);

CREATE TABLE audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    entity_name VARCHAR(100) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    details VARCHAR(500),
    changed_by VARCHAR(255),
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_entity (entity_name, entity_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_changed_at (changed_at)
);
