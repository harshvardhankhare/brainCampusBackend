package com.braincampus.student.attendance.entity;

import com.braincampus.academicYear.entity.AcademicYear;
import com.braincampus.auth.entity.Tenant;
import com.braincampus.auth.entity.User;
import com.braincampus.common.entity.BaseEntity;
import com.braincampus.schoolClass.entity.SchoolClass;
import com.braincampus.student.attendance.AttendanceSessionStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance_sessions", uniqueConstraints = @UniqueConstraint(name = "uk_attendance_session_tenant_section_date", columnNames = {
        "tenant_id", "school_class_id",
        "attendance_date" }), indexes = @Index(name = "idx_attendance_session_year_class_date", columnList = "academic_year_id,school_class_id,attendance_date"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSession extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;
    // SchoolClass is the existing combined class/section row; its ID is also
    // sectionId in this API.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;
    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marked_by_id", nullable = false)
    private User markedBy;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttendanceSessionStatus sessionStatus;
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;
}
