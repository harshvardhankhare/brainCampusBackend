package com.braincampus.exam.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ExamSubjectRequest {

    @NotNull(message = "Exam ID is required")
    @Positive(message = "Exam ID must be greater than 0")
    private Long examId;

    @NotNull(message = "Class subject ID is required")
    @Positive(message = "Class subject ID must be greater than 0")
    private Long classSubjectId;

    private LocalDate examDate;

    @NotNull(message = "Maximum marks are required")
    @Min(value = 1, message = "Maximum marks must be at least 1")
    @Max(value = 1000, message = "Maximum marks cannot exceed 1000")
    private Integer maxMarks;

    @NotNull(message = "Passing marks are required")
    @Min(value = 0, message = "Passing marks cannot be negative")
    private Integer passingMarks;

    @Size(max = 500, message = "Remarks cannot exceed 500 characters")
    private String remarks;
}