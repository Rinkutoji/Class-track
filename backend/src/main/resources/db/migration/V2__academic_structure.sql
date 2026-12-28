-- Academic years, periods, classes, enrollments and subjects.
CREATE TABLE academic_years (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(20) NOT NULL,
    start_date  DATE        NOT NULL,
    end_date    DATE        NOT NULL,
    status      VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    -- NULL unless ACTIVE, so the unique index allows only one active year.
    active_flag TINYINT AS (IF(status = 'ACTIVE', 1, NULL)) VIRTUAL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    CONSTRAINT uq_academic_years_name UNIQUE (name),
    CONSTRAINT uq_academic_years_active UNIQUE (active_flag),
    CONSTRAINT ck_academic_years_status CHECK (status IN ('PLANNED','ACTIVE','CLOSED')),
    CONSTRAINT ck_academic_years_dates CHECK (end_date > start_date)
);

CREATE TABLE grading_periods (
    id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT      NOT NULL,
    parent_id        BIGINT      NULL,
    period_type      VARCHAR(10) NOT NULL,
    code             VARCHAR(20) NOT NULL,
    name             VARCHAR(50) NOT NULL,
    start_date       DATE        NOT NULL,
    end_date         DATE        NOT NULL,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    CONSTRAINT uq_grading_periods_code UNIQUE (academic_year_id, code),
    CONSTRAINT ck_grading_periods_type CHECK (period_type IN ('MONTH','SEMESTER','ANNUAL')),
    CONSTRAINT ck_grading_periods_dates CHECK (end_date >= start_date),
    CONSTRAINT fk_grading_periods_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id),
    CONSTRAINT fk_grading_periods_parent FOREIGN KEY (parent_id) REFERENCES grading_periods (id)
);

CREATE TABLE classes (
    id                    BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    academic_year_id      BIGINT      NOT NULL,
    name                  VARCHAR(50) NOT NULL,
    grade_level           VARCHAR(20) NULL,
    score_list_visibility VARCHAR(20) NOT NULL DEFAULT 'RANK_AND_AVERAGE',
    status                VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    created_at            DATETIME(6) NOT NULL,
    updated_at            DATETIME(6) NOT NULL,
    CONSTRAINT uq_classes_name UNIQUE (academic_year_id, name),
    CONSTRAINT uq_classes_id_year UNIQUE (id, academic_year_id),
    CONSTRAINT ck_classes_visibility CHECK (score_list_visibility IN ('HIDDEN','RANK_AND_AVERAGE','FULL')),
    CONSTRAINT ck_classes_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT fk_classes_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id)
);

CREATE TABLE class_enrollments (
    id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id       BIGINT      NOT NULL,
    class_id         BIGINT      NOT NULL,
    academic_year_id BIGINT      NOT NULL,
    enrolled_on      DATE        NOT NULL,
    left_on          DATE        NULL,
    status           VARCHAR(12) NOT NULL DEFAULT 'ACTIVE',
    active_flag      TINYINT AS (IF(status = 'ACTIVE', 1, NULL)) VIRTUAL,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    -- One active class per student per academic year.
    CONSTRAINT uq_enrollments_active UNIQUE (student_id, academic_year_id, active_flag),
    CONSTRAINT ck_enrollments_status CHECK (status IN ('ACTIVE','TRANSFERRED','COMPLETED','WITHDRAWN')),
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES students (id),
    -- Composite key: the year stored here must match the class's year.
    CONSTRAINT fk_enrollments_class FOREIGN KEY (class_id, academic_year_id) REFERENCES classes (id, academic_year_id),
    INDEX ix_enrollments_class_status (class_id, status)
);

CREATE TABLE class_teachers (
    id            BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    class_id      BIGINT      NOT NULL,
    teacher_id    BIGINT      NOT NULL,
    role          VARCHAR(12) NOT NULL,
    homeroom_flag TINYINT AS (IF(role = 'HOMEROOM', 1, NULL)) VIRTUAL,
    created_at    DATETIME(6) NOT NULL,
    updated_at    DATETIME(6) NOT NULL,
    CONSTRAINT uq_class_teachers_pair UNIQUE (class_id, teacher_id),
    CONSTRAINT uq_class_teachers_homeroom UNIQUE (class_id, homeroom_flag),
    CONSTRAINT ck_class_teachers_role CHECK (role IN ('HOMEROOM','CO_MANAGER')),
    CONSTRAINT fk_class_teachers_class FOREIGN KEY (class_id) REFERENCES classes (id),
    CONSTRAINT fk_class_teachers_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (id)
);

CREATE TABLE subjects (
    id                BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code              VARCHAR(20)   NOT NULL,
    name              VARCHAR(100)  NOT NULL,
    description       VARCHAR(2000) NULL,
    default_max_score DECIMAL(6,2)  NOT NULL DEFAULT 100.00,
    status            VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE',
    created_by        BIGINT        NOT NULL,
    version           INT           NOT NULL DEFAULT 0,
    created_at        DATETIME(6)   NOT NULL,
    updated_at        DATETIME(6)   NOT NULL,
    CONSTRAINT uq_subjects_code UNIQUE (code),
    CONSTRAINT ck_subjects_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_subjects_max CHECK (default_max_score > 0),
    CONSTRAINT fk_subjects_creator FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX ix_subjects_status_name (status, name)
);

CREATE TABLE class_subjects (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    class_id    BIGINT       NOT NULL,
    subject_id  BIGINT       NOT NULL,
    coefficient DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    status      VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uq_class_subjects_pair UNIQUE (class_id, subject_id),
    CONSTRAINT ck_class_subjects_coefficient CHECK (coefficient > 0),
    CONSTRAINT ck_class_subjects_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT fk_class_subjects_class FOREIGN KEY (class_id) REFERENCES classes (id),
    CONSTRAINT fk_class_subjects_subject FOREIGN KEY (subject_id) REFERENCES subjects (id)
);

CREATE TABLE teacher_subject_assignments (
    id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    class_subject_id BIGINT      NOT NULL,
    teacher_id       BIGINT      NOT NULL,
    assigned_on      DATE        NOT NULL,
    ended_on         DATE        NULL,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    CONSTRAINT uq_assignments_pair UNIQUE (class_subject_id, teacher_id),
    CONSTRAINT fk_assignments_class_subject FOREIGN KEY (class_subject_id) REFERENCES class_subjects (id),
    CONSTRAINT fk_assignments_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (id)
);
