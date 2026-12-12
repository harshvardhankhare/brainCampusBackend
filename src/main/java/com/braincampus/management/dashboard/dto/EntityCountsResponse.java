package com.braincampus.management.dashboard.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class EntityCountsResponse {
    private long totalStudents;
    private long totalTeachers;
    private long totalSubjects;
    private long totalClasses;
    private long totalExams;
    private long totalClassSubjects;
}
