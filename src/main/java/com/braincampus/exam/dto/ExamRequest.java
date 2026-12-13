package com.braincampus.exam.dto;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ExamRequest {

    @NotBlank(message = "Exam name is required")
    @Size(max = 100, message = "Exam name cannot exceed 100 characters")
    private String name;

    @NotBlank(message = "Academic year is required")
    @Pattern(
        regexp = "^[0-9]{4}-[0-9]{4}$",
        message = "Academic year must be in YYYY-YYYY format"
    )
    private String academicYear;

    @NotNull(message = "Class ID is required")
    @Positive(message = "Class ID must be greater than 0")
    private Long classId;

    private LocalDate startDate;

    private LocalDate endDate;
}