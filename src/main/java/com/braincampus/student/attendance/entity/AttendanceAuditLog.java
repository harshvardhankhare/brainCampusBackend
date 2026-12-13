package com.braincampus.student.attendance.entity;

import com.braincampus.academicYear.entity.StudentEnrollment;
import com.braincampus.auth.entity.User;
import com.braincampus.common.entity.BaseEntity;
import com.braincampus.student.attendance.AttendanceStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance_audit_logs", indexes = @Index(name = "idx_attendance_audit_session", columnList = "attendance_session_id,changed_at"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceAuditLog extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attendance_session_id", nullable = false)
    private AttendanceSession attendanceSession;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_enrollment_id", nullable = false)
    private StudentEnrollment studentEnrollment;
    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", nullable = false, length = 20)
    private AttendanceStatus oldStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private AttendanceStatus newStatus;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_id", nullable = false)
    private User changedBy;
    @Column(nullable = false, length = 1000)
    private String reason;
    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;
}
