-- Attendance, requests, notifications, audit logs and settings.
CREATE TABLE attendance_requests (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id     BIGINT       NOT NULL,
    class_id       BIGINT       NOT NULL,
    request_type   VARCHAR(10)  NOT NULL,
    start_date     DATE         NOT NULL,
    end_date       DATE         NOT NULL,
    arrival_time   TIME         NULL,
    reason         VARCHAR(500) NOT NULL,
    status         VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    reviewed_by    BIGINT       NULL,
    reviewed_at    DATETIME(6)  NULL,
    review_comment VARCHAR(500) NULL,
    version        INT          NOT NULL DEFAULT 0,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    CONSTRAINT ck_requests_type CHECK (request_type IN ('LEAVE','LATE')),
    CONSTRAINT ck_requests_status CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
    CONSTRAINT ck_requests_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_requests_late CHECK (request_type = 'LEAVE'
        OR (arrival_time IS NOT NULL AND end_date = start_date)),
    CONSTRAINT fk_requests_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_requests_class FOREIGN KEY (class_id) REFERENCES classes (id),
    CONSTRAINT fk_requests_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id),
    INDEX ix_requests_class_status (class_id, status),
    INDEX ix_requests_student_date (student_id, start_date)
);

CREATE TABLE attendance_records (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id      BIGINT       NOT NULL,
    class_id        BIGINT       NOT NULL,
    attendance_date DATE         NOT NULL,
    status          VARCHAR(10)  NOT NULL,
    arrival_time    TIME         NULL,
    remark          VARCHAR(255) NULL,
    source          VARCHAR(15)  NOT NULL DEFAULT 'MANUAL',
    request_id      BIGINT       NULL,
    recorded_by     BIGINT       NOT NULL,
    version         INT          NOT NULL DEFAULT 0,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    CONSTRAINT uq_attendance_day UNIQUE (student_id, class_id, attendance_date),
    CONSTRAINT ck_attendance_status CHECK (status IN ('PRESENT','ABSENT','LATE','EXCUSED')),
    CONSTRAINT ck_attendance_source CHECK (source IN ('MANUAL','LEAVE_REQUEST','LATE_REQUEST')),
    CONSTRAINT fk_attendance_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_attendance_class FOREIGN KEY (class_id) REFERENCES classes (id),
    CONSTRAINT fk_attendance_request FOREIGN KEY (request_id) REFERENCES attendance_requests (id),
    CONSTRAINT fk_attendance_recorder FOREIGN KEY (recorded_by) REFERENCES users (id),
    INDEX ix_attendance_class_date (class_id, attendance_date)
);

CREATE TABLE request_attachments (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    request_id    BIGINT       NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_name   VARCHAR(100) NOT NULL,
    mime_type     VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uq_attachments_stored_name UNIQUE (stored_name),
    CONSTRAINT fk_attachments_request FOREIGN KEY (request_id) REFERENCES attendance_requests (id)
);

CREATE TABLE notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(30)  NOT NULL,
    title      VARCHAR(150) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    link       VARCHAR(255) NULL,
    read_at    DATETIME(6)  NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX ix_notifications_user (user_id, read_at, created_at)
);

CREATE TABLE audit_logs (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_id    BIGINT      NULL,
    action      VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id   BIGINT      NULL,
    old_value   JSON        NULL,
    new_value   JSON        NULL,
    ip_address  VARCHAR(45) NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id),
    INDEX ix_audit_entity (entity_type, entity_id),
    INDEX ix_audit_actor (actor_id, created_at)
);

CREATE TABLE system_settings (
    setting_key   VARCHAR(50)  NOT NULL PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    updated_by    BIGINT       NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT fk_settings_user FOREIGN KEY (updated_by) REFERENCES users (id)
);

INSERT INTO system_settings (setting_key, setting_value, created_at, updated_at) VALUES
    ('school.days', 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('uploads.enabled', 'false', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));
