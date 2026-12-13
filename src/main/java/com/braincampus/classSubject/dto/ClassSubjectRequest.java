package com.braincampus.classSubject.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClassSubjectRequest {

    @NotNull(message = "Class ID is required")
    @Positive(message = "Class ID must be greater than 0")
    private Long classId;

    @NotNull(message = "Subject ID is required")
    @Positive(message = "Subject ID must be greater than 0")
    private Long subjectId;

    @NotBlank(message = "Academic year is required")
    @Pattern(
        regexp = "^[0-9]{4}-[0-9]{4}$",
        message = "Academic year must be in YYYY-YYYY format"
    )
    private String academicYear;

    @NotNull(message = "Weekly periods are required")
    @Min(value = 1, message = "Weekly periods must be at least 1")
    @Max(value = 20, message = "Weekly periods cannot exceed 20")
    private Integer weeklyPeriods;

    @Positive(message = "Teacher ID must be greater than 0")
    private Long teacherId;
}