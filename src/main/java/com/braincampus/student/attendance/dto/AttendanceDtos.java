package com.braincampus.student.attendance.dto;

import com.braincampus.student.attendance.AttendanceSessionStatus;
import com.braincampus.student.attendance.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AttendanceDtos {
    private AttendanceDtos() {
    }

    public record Mark(@NotNull Long enrollmentId, @NotNull AttendanceStatus status, String remarks) {
    }

    public record Create(@NotNull Long academicYearId, @NotNull Long classId, @NotNull Long sectionId,
            @NotNull LocalDate attendanceDate, @NotEmpty List<@Valid Mark> attendance) {
    }

    public record Update(@NotEmpty List<@Valid Mark> attendance) {
    }

    public record Correction(@NotEmpty List<@Valid Mark> attendance, @NotBlank String reason) {
    }

    public record Roster(Long studentId, Long enrollmentId, String admissionNumber, String rollNumber,
            String studentName, AttendanceStatus attendanceStatus, Long attendanceSessionId,
            AttendanceSessionStatus sessionStatus) {
    }

    public record Entry(Long enrollmentId, Long studentId, String studentName, AttendanceStatus status, String remarks,
            LocalDateTime markedAt) {
    }

    public record Session(Long id, Long academicYearId, String academicYear, Long classId, Long sectionId,
            String className, String section, LocalDate attendanceDate, Long markedById, AttendanceSessionStatus status,
            LocalDateTime submittedAt, List<Entry> attendance) {
    }

    public record Report(Long subjectId, Long academicYearId, LocalDate dateFrom, LocalDate dateTo, long markedDays,
            long present, long absent, long late, long halfDay, long onLeave, double attendancePercentage) {
    }
}
