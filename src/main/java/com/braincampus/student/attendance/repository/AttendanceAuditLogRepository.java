package com.braincampus.student.attendance.repository;

import com.braincampus.student.attendance.entity.AttendanceAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AttendanceAuditLogRepository extends JpaRepository<AttendanceAuditLog, Long> {
    List<AttendanceAuditLog> findAllByAttendanceSessionIdOrderByChangedAtAsc(Long sessionId);
}
