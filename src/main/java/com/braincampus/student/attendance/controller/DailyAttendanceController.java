package com.braincampus.student.attendance.controller;

import com.braincampus.common.dto.ApiResponse;
import com.braincampus.student.attendance.dto.AttendanceDtos.*;
import com.braincampus.student.attendance.service.DailyAttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class DailyAttendanceController {
    private final DailyAttendanceService service;

    @GetMapping("/roster")
    @PreAuthorize("hasAuthority('VIEW_ATTENDANCE')")
    public ResponseEntity<ApiResponse<List<Roster>>> roster(@RequestParam Long academicYearId,
            @RequestParam Long classId, @RequestParam Long sectionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ok("Attendance roster fetched", service.roster(academicYearId, classId, sectionId, date));
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasAuthority('CREATE_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Session>> create(@Valid @RequestBody Create req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<Session>builder().success(true)
                .message("Attendance register created").data(service.create(req)).build());
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAuthority('VIEW_ATTENDANCE')")
    public ResponseEntity<ApiResponse<List<Session>>> list(@RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId, @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ok("Attendance sessions fetched", service.list(academicYearId, classId, sectionId, dateFrom, dateTo));
    }

    @GetMapping("/sessions/{id}")
    @PreAuthorize("hasAuthority('VIEW_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Session>> get(@PathVariable Long id) {
        return ok("Attendance session fetched", service.get(id));
    }

    @PutMapping("/sessions/{id}")
    @PreAuthorize("hasAuthority('UPDATE_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Session>> update(@PathVariable Long id, @Valid @RequestBody Update req) {
        return ok("Draft attendance updated", service.update(id, req));
    }

    @PostMapping("/sessions/{id}/submit")
    @PreAuthorize("hasAuthority('UPDATE_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Session>> submit(@PathVariable Long id) {
        return ok("Attendance submitted", service.submit(id));
    }

    @PostMapping("/sessions/{id}/corrections")
    @PreAuthorize("hasAuthority('CORRECT_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Session>> correct(@PathVariable Long id, @Valid @RequestBody Correction req) {
        return ok("Attendance correction recorded", service.correct(id, req));
    }

    @GetMapping("/reports/student/{studentId}")
    @PreAuthorize("hasAuthority('VIEW_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Report>> studentReport(@PathVariable Long studentId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ok("Student attendance report fetched",
                service.studentReport(studentId, academicYearId, dateFrom, dateTo));
    }

    @GetMapping("/reports/section/{sectionId}")
    @PreAuthorize("hasAuthority('VIEW_ATTENDANCE')")
    public ResponseEntity<ApiResponse<Report>> sectionReport(@PathVariable Long sectionId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ok("Section attendance report fetched",
                service.sectionReport(sectionId, academicYearId, dateFrom, dateTo));
    }

    private <T> ResponseEntity<ApiResponse<T>> ok(String message, T data) {
        return ResponseEntity.ok(ApiResponse.<T>builder().success(true).message(message).data(data).build());
    }
}
