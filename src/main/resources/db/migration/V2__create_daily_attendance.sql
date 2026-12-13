CREATE TABLE attendance_sessions (
 id BIGSERIAL PRIMARY KEY, created_at TIMESTAMP, updated_at TIMESTAMP, deleted BOOLEAN NOT NULL DEFAULT FALSE,
 tenant_id BIGINT NOT NULL REFERENCES tenants(id), academic_year_id BIGINT NOT NULL REFERENCES academic_years(id),
 school_class_id BIGINT NOT NULL REFERENCES school_classes(id), attendance_date DATE NOT NULL,
 marked_by_id BIGINT NOT NULL REFERENCES users(id), session_status VARCHAR(20) NOT NULL, submitted_at TIMESTAMP,
 CONSTRAINT uk_attendance_session_tenant_section_date UNIQUE(tenant_id,school_class_id,attendance_date)
);
CREATE INDEX idx_attendance_session_year_class_date ON attendance_sessions(academic_year_id,school_class_id,attendance_date);
CREATE TABLE student_attendance_entries (
 id BIGSERIAL PRIMARY KEY, created_at TIMESTAMP, updated_at TIMESTAMP, deleted BOOLEAN NOT NULL DEFAULT FALSE,
 attendance_session_id BIGINT NOT NULL REFERENCES attendance_sessions(id), student_enrollment_id BIGINT NOT NULL REFERENCES student_enrollments(id),
 attendance_status VARCHAR(20) NOT NULL, remarks VARCHAR(500), marked_at TIMESTAMP NOT NULL,
 CONSTRAINT uk_attendance_entry_session_enrollment UNIQUE(attendance_session_id,student_enrollment_id)
);
CREATE INDEX idx_attendance_entry_enrollment ON student_attendance_entries(student_enrollment_id);
CREATE TABLE attendance_audit_logs (
 id BIGSERIAL PRIMARY KEY, created_at TIMESTAMP, updated_at TIMESTAMP, deleted BOOLEAN NOT NULL DEFAULT FALSE,
 attendance_session_id BIGINT NOT NULL REFERENCES attendance_sessions(id), student_enrollment_id BIGINT NOT NULL REFERENCES student_enrollments(id),
 old_status VARCHAR(20) NOT NULL, new_status VARCHAR(20) NOT NULL, changed_by_id BIGINT NOT NULL REFERENCES users(id),
 reason VARCHAR(1000) NOT NULL, changed_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_attendance_audit_session ON attendance_audit_logs(attendance_session_id,changed_at);

INSERT INTO permissions(name,description,deleted)
VALUES ('CREATE_ATTENDANCE','Create attendance registers',FALSE),
       ('VIEW_ATTENDANCE','View attendance registers and reports',FALSE),
       ('UPDATE_ATTENDANCE','Update draft registers and submit attendance',FALSE),
       ('CORRECT_ATTENDANCE','Correct submitted attendance with an audit reason',FALSE)
ON CONFLICT (name) DO NOTHING;
