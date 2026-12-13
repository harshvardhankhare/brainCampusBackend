package com.braincampus.student.attendance.repository;

import com.braincampus.student.attendance.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    Optional<AttendanceSession> findByIdAndTenantIdAndDeletedFalse(Long id, Long tenantId);

    Optional<AttendanceSession> findByTenantIdAndSchoolClassIdAndAttendanceDateAndDeletedFalse(Long tenantId,
            Long classId, LocalDate date);

    List<AttendanceSession> findAllByTenantIdAndDeletedFalse(Long tenantId);
}
