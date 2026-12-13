package com.braincampus.student.attendance.repository;

import com.braincampus.student.attendance.entity.AttendanceEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AttendanceEntryRepository extends JpaRepository<AttendanceEntry, Long> {
    List<AttendanceEntry> findAllByAttendanceSessionIdAndAttendanceSessionTenantIdAndDeletedFalse(Long sessionId,
            Long tenantId);

    Optional<AttendanceEntry> findByAttendanceSessionIdAndStudentEnrollmentIdAndAttendanceSessionTenantIdAndDeletedFalse(
            Long sessionId, Long enrollmentId, Long tenantId);
}
