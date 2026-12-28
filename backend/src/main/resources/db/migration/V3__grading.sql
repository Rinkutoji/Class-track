-- Grading configuration, assessments, scores and published results.
CREATE TABLE grading_rules (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT       NOT NULL,
    class_subject_id BIGINT       NULL,
    period_type      VARCHAR(10)  NOT NULL,
    rule_version     INT          NOT NULL DEFAULT 1,
    missing_policy   VARCHAR(12)  NOT NULL DEFAULT 'INCOMPLETE',
    pass_threshold   DECIMAL(5,2) NOT NULL,
    status           VARCHAR(10)  NOT NULL DEFAULT 'DRAFT',
    -- 0 stands for "year default" so that NULL rows are still unique.
    scope_key        BIGINT AS (IFNULL(class_subject_id, 0)) VIRTUAL,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    CONSTRAINT uq_grading_rules_scope UNIQUE (academic_year_id, scope_key, period_type, rule_version),
    CONSTRAINT ck_grading_rules_type CHECK (period_type IN ('MONTH','SEMESTER','ANNUAL')),
    CONSTRAINT ck_grading_rules_missing CHECK (missing_policy IN ('INCOMPLETE','ZERO','REWEIGHT')),
    CONSTRAINT ck_grading_rules_status CHECK (status IN ('DRAFT','ACTIVE','RETIRED')),
    CONSTRAINT ck_grading_rules_threshold CHECK (pass_threshold BETWEEN 0 AND 100),
    CONSTRAINT fk_grading_rules_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id),
    CONSTRAINT fk_grading_rules_class_subject FOREIGN KEY (class_subject_id) REFERENCES class_subjects (id)
);

CREATE TABLE grading_rule_items (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    rule_id    BIGINT       NOT NULL,
    component  VARCHAR(20)  NOT NULL,
    weight     DECIMAL(5,2) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT uq_rule_items_component UNIQUE (rule_id, component),
    CONSTRAINT ck_rule_items_component CHECK (component IN ('HOMEWORK','ASSIGNMENT','QUIZ','PARTICIPATION',
        'MONTHLY_EXAM','MONTHLY_AVERAGE','SEMESTER_EXAM','SEMESTER_1','SEMESTER_2')),
    CONSTRAINT ck_rule_items_weight CHECK (weight > 0 AND weight <= 100),
    CONSTRAINT fk_rule_items_rule FOREIGN KEY (rule_id) REFERENCES grading_rules (id)
);

CREATE TABLE grade_scales (
    id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT      NOT NULL,
    name             VARCHAR(50) NOT NULL,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    CONSTRAINT uq_grade_scales_year UNIQUE (academic_year_id),
    CONSTRAINT fk_grade_scales_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id)
);

CREATE TABLE grade_scale_bands (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    scale_id    BIGINT       NOT NULL,
    letter      VARCHAR(5)   NOT NULL,
    min_percent DECIMAL(5,2) NOT NULL,
    remark      VARCHAR(100) NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uq_bands_letter UNIQUE (scale_id, letter),
    CONSTRAINT uq_bands_min UNIQUE (scale_id, min_percent),
    CONSTRAINT ck_bands_min CHECK (min_percent BETWEEN 0 AND 100),
    CONSTRAINT fk_bands_scale FOREIGN KEY (scale_id) REFERENCES grade_scales (id)
);

CREATE TABLE assessments (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    class_subject_id  BIGINT       NOT NULL,
    grading_period_id BIGINT       NOT NULL,
    assessment_type   VARCHAR(20)  NOT NULL,
    title             VARCHAR(150) NOT NULL,
    max_score         DECIMAL(6,2) NOT NULL,
    assessment_date   DATE         NOT NULL,
    created_by        BIGINT       NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    CONSTRAINT ck_assessments_type CHECK (assessment_type IN ('HOMEWORK','ASSIGNMENT','QUIZ','PARTICIPATION',
        'MONTHLY_EXAM','SEMESTER_EXAM')),
    CONSTRAINT ck_assessments_max CHECK (max_score > 0),
    CONSTRAINT fk_assessments_class_subject FOREIGN KEY (class_subject_id) REFERENCES class_subjects (id),
    CONSTRAINT fk_assessments_period FOREIGN KEY (grading_period_id) REFERENCES grading_periods (id),
    CONSTRAINT fk_assessments_creator FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX ix_assessments_subject_period (class_subject_id, grading_period_id)
);

CREATE TABLE scores (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT       NOT NULL,
    enrollment_id BIGINT       NOT NULL,
    score         DECIMAL(6,2) NULL,
    status        VARCHAR(10)  NOT NULL DEFAULT 'SCORED',
    entered_by    BIGINT       NOT NULL,
    version       INT          NOT NULL DEFAULT 0,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uq_scores_entry UNIQUE (assessment_id, enrollment_id),
    CONSTRAINT ck_scores_value CHECK (score >= 0),
    CONSTRAINT ck_scores_status CHECK ((status = 'SCORED' AND score IS NOT NULL)
        OR (status = 'EXEMPT' AND score IS NULL)),
    CONSTRAINT fk_scores_assessment FOREIGN KEY (assessment_id) REFERENCES assessments (id),
    CONSTRAINT fk_scores_enrollment FOREIGN KEY (enrollment_id) REFERENCES class_enrollments (id),
    CONSTRAINT fk_scores_user FOREIGN KEY (entered_by) REFERENCES users (id)
);

CREATE TABLE score_history (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    score_id   BIGINT       NOT NULL,
    old_score  DECIMAL(6,2) NULL,
    new_score  DECIMAL(6,2) NULL,
    old_status VARCHAR(10)  NULL,
    new_status VARCHAR(10)  NOT NULL,
    reason     VARCHAR(255) NULL,
    changed_by BIGINT       NOT NULL,
    changed_at DATETIME(6)  NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_score_history_score FOREIGN KEY (score_id) REFERENCES scores (id),
    CONSTRAINT fk_score_history_user FOREIGN KEY (changed_by) REFERENCES users (id),
    INDEX ix_score_history_score (score_id, changed_at)
);

CREATE TABLE result_publications (
    id                BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    class_id          BIGINT      NOT NULL,
    grading_period_id BIGINT      NOT NULL,
    revision          INT         NOT NULL DEFAULT 1,
    status            VARCHAR(12) NOT NULL DEFAULT 'PUBLISHED',
    stale             BOOLEAN     NOT NULL DEFAULT FALSE,
    rules_snapshot    JSON        NOT NULL,
    published_by      BIGINT      NOT NULL,
    published_at      DATETIME(6) NOT NULL,
    created_at        DATETIME(6) NOT NULL,
    updated_at        DATETIME(6) NOT NULL,
    CONSTRAINT uq_publications_revision UNIQUE (class_id, grading_period_id, revision),
    CONSTRAINT ck_publications_status CHECK (status IN ('PUBLISHED','SUPERSEDED','WITHDRAWN')),
    CONSTRAINT fk_publications_class FOREIGN KEY (class_id) REFERENCES classes (id),
    CONSTRAINT fk_publications_period FOREIGN KEY (grading_period_id) REFERENCES grading_periods (id),
    CONSTRAINT fk_publications_user FOREIGN KEY (published_by) REFERENCES users (id)
);

CREATE TABLE student_subject_results (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    publication_id   BIGINT       NOT NULL,
    enrollment_id    BIGINT       NOT NULL,
    class_subject_id BIGINT       NOT NULL,
    percent          DECIMAL(5,2) NULL,
    letter           VARCHAR(5)   NULL,
    status           VARCHAR(12)  NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    CONSTRAINT uq_subject_results UNIQUE (publication_id, enrollment_id, class_subject_id),
    CONSTRAINT ck_subject_results_status CHECK (status IN ('COMPLETE','INCOMPLETE')),
    CONSTRAINT fk_subject_results_publication FOREIGN KEY (publication_id) REFERENCES result_publications (id),
    CONSTRAINT fk_subject_results_enrollment FOREIGN KEY (enrollment_id) REFERENCES class_enrollments (id),
    CONSTRAINT fk_subject_results_class_subject FOREIGN KEY (class_subject_id) REFERENCES class_subjects (id)
);

CREATE TABLE student_period_results (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    publication_id BIGINT       NOT NULL,
    enrollment_id  BIGINT       NOT NULL,
    average        DECIMAL(5,2) NULL,
    class_rank     INT          NULL,
    passed         BOOLEAN      NULL,
    status         VARCHAR(12)  NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    CONSTRAINT uq_period_results UNIQUE (publication_id, enrollment_id),
    CONSTRAINT ck_period_results_status CHECK (status IN ('COMPLETE','INCOMPLETE')),
    CONSTRAINT fk_period_results_publication FOREIGN KEY (publication_id) REFERENCES result_publications (id),
    CONSTRAINT fk_period_results_enrollment FOREIGN KEY (enrollment_id) REFERENCES class_enrollments (id)
);
