package com.braincampus.exam.dto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class StudentResultRequest {

    @NotNull(message = "Student ID is required")
    @Positive(message = "Student ID must be greater than 0")
    private Long studentId;

    @NotNull(message = "Exam subject ID is required")
    @Positive(message = "Exam subject ID must be greater than 0")
    private Long examSubjectId;

    @NotNull(message = "Marks obtained are required")
    @DecimalMin(
            value = "0.0",
            message = "Marks cannot be negative"
    )
    private BigDecimal marksObtained;

    @Size(max = 500, message = "Remarks cannot exceed 500 characters")
    private String remarks;
}