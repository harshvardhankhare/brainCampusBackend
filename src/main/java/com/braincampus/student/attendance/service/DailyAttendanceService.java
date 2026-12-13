package com.braincampus.student.attendance.service;

import com.braincampus.academicYear.entity.*;
import com.braincampus.academicYear.repository.*;
import com.braincampus.auth.entity.User;
import com.braincampus.auth.repository.UserRepository;
import com.braincampus.exception.*;
import com.braincampus.schoolClass.entity.SchoolClass;
import com.braincampus.schoolClass.repository.SchoolClassRepository;
import com.braincampus.security.SecurityUtils;
import com.braincampus.student.attendance.*;
import com.braincampus.student.attendance.dto.AttendanceDtos.*;
import com.braincampus.student.attendance.entity.*;
import com.braincampus.student.attendance.repository.*;
import com.braincampus.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DailyAttendanceService {
    private final AttendanceSessionRepository sessions;
    private final AttendanceEntryRepository entries;
    private final AttendanceAuditLogRepository audits;
    private final StudentEnrollmentRepository enrollments;
    private final AcademicYearRepository years;
    private final SchoolClassRepository classes;
    private final StudentRepository students;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<Roster> roster(Long yearId, Long classId, Long sectionId, LocalDate date) {
        long tenant = SecurityUtils.getCurrentTenantId();
        AcademicYear year = year(yearId, tenant);
        SchoolClass sc = schoolClass(sectionId, tenant, year);
        if (!Objects.equals(classId, sectionId))
            throw new BadRequestException(
                    "With the current model classId and sectionId must be the same SchoolClass ID");
        AttendanceSession session = sessions
                .findByTenantIdAndSchoolClassIdAndAttendanceDateAndDeletedFalse(tenant, sc.getId(), date).orElse(null);
        Map<Long, AttendanceEntry> byEnrollment = session == null ? Map.of()
                : entries
                        .findAllByAttendanceSessionIdAndAttendanceSessionTenantIdAndDeletedFalse(session.getId(),
                                tenant)
                        .stream().collect(Collectors.toMap(e -> e.getStudentEnrollment().getId(), Function.identity()));
        return enrollments.findAllBySchoolClassIdAndAcademicYearIdAndTenantId(sc.getId(), year.getId(), tenant).stream()
                .filter(e -> Boolean.TRUE.equals(e.getActive()) && !Boolean.TRUE.equals(e.getDeleted())
                        && !Boolean.TRUE.equals(e.getStudent().getDeleted()))
                .sorted(Comparator.comparing(e -> e.getStudent().getRoleNumber())).map(e -> {
                    var a = byEnrollment.get(e.getId());
                    return new Roster(e.getStudent().getId(), e.getId(), e.getStudent().getRoleNumber(),
                            e.getStudent().getRoleNumber(),
                            name(e.getStudent().getFirstName(), e.getStudent().getLastName()),
                            a == null ? null : a.getAttendanceStatus(), session == null ? null : session.getId(),
                            session == null ? null : session.getSessionStatus());
                }).toList();
    }

    @Transactional
    public Session create(Create req) {
        long tenant = SecurityUtils.getCurrentTenantId();
        AcademicYear year = year(req.academicYearId(), tenant);
        SchoolClass sc = schoolClass(req.sectionId(), tenant, year);
        validatePair(req.classId(), req.sectionId());
        validateAttendanceDate(year, req.attendanceDate());
        if (sessions.findByTenantIdAndSchoolClassIdAndAttendanceDateAndDeletedFalse(tenant, sc.getId(),
                req.attendanceDate()).isPresent())
            throw new DuplicateResourceException("Attendance session already exists for this section and date");
        User marker = user(tenant);
        AttendanceSession session = sessions.save(AttendanceSession.builder().tenant(marker.getTenant())
                .academicYear(year).schoolClass(sc).attendanceDate(req.attendanceDate()).markedBy(marker)
                .sessionStatus(AttendanceSessionStatus.DRAFT).build());
        List<StudentEnrollment> selected = validateEnrollments(req.attendance(), year, sc, tenant);
        for (int i = 0; i < selected.size(); i++) {
            Mark mark = req.attendance().get(i);
            entries.save(AttendanceEntry.builder().attendanceSession(session).studentEnrollment(selected.get(i))
                    .attendanceStatus(mark.status()).remarks(mark.remarks()).markedAt(LocalDateTime.now()).build());
        }
        return map(session);
    }

    @Transactional(readOnly = true)
    public List<Session> list(Long yearId, Long classId, Long sectionId, LocalDate from, LocalDate to) {
        long tenant = SecurityUtils.getCurrentTenantId();
        if (from != null && to != null && from.isAfter(to))
            throw new BadRequestException("dateFrom must be on or before dateTo");
        return sessions.findAllByTenantIdAndDeletedFalse(tenant).stream()
                .filter(s -> yearId == null || s.getAcademicYear().getId().equals(yearId))
                .filter(s -> sectionId == null || s.getSchoolClass().getId().equals(sectionId))
                .filter(s -> classId == null || s.getSchoolClass().getId().equals(classId))
                .filter(s -> from == null || !s.getAttendanceDate().isBefore(from))
                .filter(s -> to == null || !s.getAttendanceDate().isAfter(to))
                .sorted(Comparator.comparing(AttendanceSession::getAttendanceDate).reversed()).map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public Session get(Long id) {
        return map(session(id, SecurityUtils.getCurrentTenantId()));
    }

    @Transactional
    public Session update(Long id, Update req) {
        long tenant = SecurityUtils.getCurrentTenantId();
        AttendanceSession s = session(id, tenant);
        if (s.getSessionStatus() != AttendanceSessionStatus.DRAFT)
            throw new BadRequestException("Only DRAFT attendance sessions can be updated");
        replace(s, req.attendance(), tenant);
        return map(s);
    }

    @Transactional
    public Session submit(Long id) {
        AttendanceSession s = session(id, SecurityUtils.getCurrentTenantId());
        if (s.getSessionStatus() != AttendanceSessionStatus.DRAFT)
            throw new BadRequestException("Only DRAFT sessions can be submitted");
        if (entries.findAllByAttendanceSessionIdAndAttendanceSessionTenantIdAndDeletedFalse(id,
                SecurityUtils.getCurrentTenantId()).isEmpty())
            throw new BadRequestException("Cannot submit an empty register");
        s.setSessionStatus(AttendanceSessionStatus.SUBMITTED);
        s.setSubmittedAt(LocalDateTime.now());
        return map(sessions.save(s));
    }

    @Transactional
    public Session correct(Long id, Correction req) {
        long tenant = SecurityUtils.getCurrentTenantId();
        AttendanceSession s = session(id, tenant);
        if (s.getSessionStatus() != AttendanceSessionStatus.SUBMITTED)
            throw new BadRequestException("Only SUBMITTED sessions can be corrected");
        if (req.reason().isBlank())
            throw new BadRequestException("Correction reason is required");
        List<StudentEnrollment> valid = validateEnrollments(req.attendance(), s.getAcademicYear(), s.getSchoolClass(),
                tenant);
        User actor = user(tenant);
        for (int i = 0; i < valid.size(); i++) {
            Mark m = req.attendance().get(i);
            AttendanceEntry e = entries
                    .findByAttendanceSessionIdAndStudentEnrollmentIdAndAttendanceSessionTenantIdAndDeletedFalse(id,
                            valid.get(i).getId(), tenant)
                    .orElseThrow(() -> new BadRequestException("Cannot add new enrollments during correction"));
            if (e.getAttendanceStatus() != m.status() || !Objects.equals(e.getRemarks(), m.remarks())) {
                audits.save(AttendanceAuditLog.builder().attendanceSession(s).studentEnrollment(valid.get(i))
                        .oldStatus(e.getAttendanceStatus()).newStatus(m.status()).changedBy(actor)
                        .reason(req.reason().trim()).changedAt(LocalDateTime.now()).build());
                e.setAttendanceStatus(m.status());
                e.setRemarks(m.remarks());
                e.setMarkedAt(LocalDateTime.now());
                entries.save(e);
            }
        }
        return map(s);
    }

    @Transactional(readOnly = true)
    public Report studentReport(Long studentId, Long yearId, LocalDate from, LocalDate to) {
        long tenant = SecurityUtils.getCurrentTenantId();
        students.findByIdAndTenantId(studentId, tenant)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        List<AttendanceEntry> all = allEntries(tenant).stream()
                .filter(e -> e.getStudentEnrollment().getStudent().getId().equals(studentId))
                .filter(e -> yearId == null || e.getAttendanceSession().getAcademicYear().getId().equals(yearId))
                .filter(e -> inRange(e, from, to)).toList();
        return report(studentId, yearId, from, to, all);
    }

    @Transactional(readOnly = true)
    public Report sectionReport(Long sectionId, Long yearId, LocalDate from, LocalDate to) {
        long tenant = SecurityUtils.getCurrentTenantId();
        SchoolClass sc = classes.findByIdAndTenantId(sectionId, tenant)
                .filter(c -> !Boolean.TRUE.equals(c.getDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException("Section not found"));
        List<AttendanceEntry> all = allEntries(tenant).stream()
                .filter(e -> e.getAttendanceSession().getSchoolClass().getId().equals(sc.getId()))
                .filter(e -> yearId == null || e.getAttendanceSession().getAcademicYear().getId().equals(yearId))
                .filter(e -> inRange(e, from, to)).toList();
        return report(sectionId, yearId, from, to, all);
    }

    private Report report(Long id, Long year, LocalDate from, LocalDate to, List<AttendanceEntry> es) {
        long p = count(es, AttendanceStatus.PRESENT), a = count(es, AttendanceStatus.ABSENT),
                l = count(es, AttendanceStatus.LATE), h = count(es, AttendanceStatus.HALF_DAY),
                leave = count(es, AttendanceStatus.ON_LEAVE);
        long marked = es.stream().map(e -> e.getAttendanceSession().getAttendanceDate()).distinct().count();
        long eligible = p + a + l + h;
        return new Report(id, year, from, to, marked, p, a, l, h, leave,
                eligible == 0 ? 0.0 : Math.round((p + l) * 10000.0 / eligible) / 100.0);
    }

    private long count(List<AttendanceEntry> es, AttendanceStatus st) {
        return es.stream().filter(e -> e.getAttendanceStatus() == st).count();
    }

    private boolean inRange(AttendanceEntry e, LocalDate f, LocalDate t) {
        LocalDate d = e.getAttendanceSession().getAttendanceDate();
        return (f == null || !d.isBefore(f)) && (t == null || !d.isAfter(t));
    }

    private List<AttendanceEntry> allEntries(long tenant) {
        return sessions.findAllByTenantIdAndDeletedFalse(tenant).stream()
                .filter(s -> s.getSessionStatus() != AttendanceSessionStatus.DRAFT)
                .flatMap(s -> entries
                        .findAllByAttendanceSessionIdAndAttendanceSessionTenantIdAndDeletedFalse(s.getId(), tenant)
                        .stream())
                .toList();
    }

    private void replace(AttendanceSession s, List<Mark> marks, long tenant) {
        List<StudentEnrollment> es = validateEnrollments(marks, s.getAcademicYear(), s.getSchoolClass(), tenant);
        Map<Long, AttendanceEntry> old = entries
                .findAllByAttendanceSessionIdAndAttendanceSessionTenantIdAndDeletedFalse(s.getId(), tenant).stream()
                .collect(Collectors.toMap(e -> e.getStudentEnrollment().getId(), Function.identity()));
        Set<Long> retained = es.stream().map(StudentEnrollment::getId).collect(Collectors.toSet());
        old.values().stream().filter(e -> !retained.contains(e.getStudentEnrollment().getId())).forEach(e -> {
            e.setDeleted(true);
            entries.save(e);
        });
        for (int i = 0; i < es.size(); i++) {
            Mark m = marks.get(i);
            AttendanceEntry e = old.get(es.get(i).getId());
            if (e == null)
                e = AttendanceEntry.builder().attendanceSession(s).studentEnrollment(es.get(i)).build();
            e.setAttendanceStatus(m.status());
            e.setRemarks(m.remarks());
            e.setMarkedAt(LocalDateTime.now());
            entries.save(e);
        }
    }

    private List<StudentEnrollment> validateEnrollments(List<Mark> marks, AcademicYear year, SchoolClass sc,
            long tenant) {
        Set<Long> ids = new HashSet<>();
        for (Mark m : marks)
            if (!ids.add(m.enrollmentId()))
                throw new DuplicateResourceException("Duplicate enrollment ID in attendance request");
        List<StudentEnrollment> result = new ArrayList<>();
        for (Mark m : marks) {
            StudentEnrollment e = enrollments.findByIdAndTenantId(m.enrollmentId(), tenant)
                    .filter(x -> !Boolean.TRUE.equals(x.getDeleted()) && Boolean.TRUE.equals(x.getActive())
                            && x.getAcademicYear().getId().equals(year.getId())
                            && x.getSchoolClass().getId().equals(sc.getId()))
                    .orElseThrow(() -> new BadRequestException(
                            "Enrollment is not active in the selected academic year and section"));
            result.add(e);
        }
        return result;
    }

    private AttendanceSession session(Long id, long tenant) {
        return sessions.findByIdAndTenantIdAndDeletedFalse(id, tenant)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found"));
    }

    private AcademicYear year(Long id, long tenant) {
        return years.findByIdAndTenantId(id, tenant).filter(y -> !Boolean.TRUE.equals(y.getDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found"));
    }

    private SchoolClass schoolClass(Long id, long tenant, AcademicYear y) {
        SchoolClass c = classes.findByIdAndTenantId(id, tenant)
                .filter(x -> !Boolean.TRUE.equals(x.getDeleted()) && Boolean.TRUE.equals(x.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Section not found"));
        if (!c.getAcademicYear().equals(y.getName()))
            throw new BadRequestException("Class does not belong to selected academic year");
        return c;
    }

    private void validatePair(Long c, Long s) {
        if (!Objects.equals(c, s))
            throw new BadRequestException(
                    "With the current model classId and sectionId must be the same SchoolClass ID");
    }

    private void validateAttendanceDate(AcademicYear y, LocalDate d) {
        if (d.isBefore(y.getStartDate()) || d.isAfter(y.getEndDate()))
            throw new BadRequestException("Attendance date is outside the academic year");
    }

    private User user(long tenant) {
        return users.findByIdAndTenantId(SecurityUtils.getCurrentUserId(), tenant)
                .orElseThrow(() -> new ForbiddenException("Authenticated user does not belong to this tenant"));
    }

    private Session map(AttendanceSession s) {
        List<Entry> es = entries
                .findAllByAttendanceSessionIdAndAttendanceSessionTenantIdAndDeletedFalse(s.getId(),
                        s.getTenant().getId())
                .stream()
                .map(e -> new Entry(e.getStudentEnrollment().getId(), e.getStudentEnrollment().getStudent().getId(),
                        name(e.getStudentEnrollment().getStudent().getFirstName(),
                                e.getStudentEnrollment().getStudent().getLastName()),
                        e.getAttendanceStatus(), e.getRemarks(), e.getMarkedAt()))
                .toList();
        SchoolClass c = s.getSchoolClass();
        return new Session(s.getId(), s.getAcademicYear().getId(), s.getAcademicYear().getName(), c.getId(), c.getId(),
                c.getName(), c.getSection(), s.getAttendanceDate(), s.getMarkedBy().getId(), s.getSessionStatus(),
                s.getSubmittedAt(), es);
    }

    private String name(String f, String l) {
        return l == null || l.isBlank() ? f : f + " " + l;
    }
}
