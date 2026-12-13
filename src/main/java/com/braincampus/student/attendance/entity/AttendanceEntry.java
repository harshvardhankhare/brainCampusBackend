package com.braincampus.student.attendance.entity;

import com.braincampus.academicYear.entity.StudentEnrollment;
import com.braincampus.common.entity.BaseEntity;
import com.braincampus.student.attendance.AttendanceStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_attendance_entries", uniqueConstraints = @UniqueConstraint(name = "uk_attendance_entry_session_enrollment", columnNames = {
        "attendance_session_id",
        "student_enrollment_id" }), indexes = @Index(name = "idx_attendance_entry_enrollment", columnList = "student_enrollment_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceEntry extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attendance_session_id", nullable = false)
    private AttendanceSession attendanceSession;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_enrollment_id", nullable = false)
    private StudentEnrollment studentEnrollment;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttendanceStatus attendanceStatus;
    @Column(length = 500)
    private String remarks;
    @Column(name = "marked_at", nullable = false)
    private LocalDateTime markedAt;
}
