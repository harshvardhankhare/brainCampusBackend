package com.braincampus.common.dto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private boolean success;

    private String message;

    private Map<String, String> errors;

    private T data;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
