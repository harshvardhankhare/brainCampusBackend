package com.braincampus.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StudentRegisterRequest {

    @NotBlank(message = "School code is required")
    @Size(min = 3, max = 50, message = "School code must be between 3 and 50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_-]+$",
        message = "School code can contain only letters, numbers, hyphens and underscores"
    )
    private String schoolCode;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    @Size(max = 254, message = "Email cannot exceed 254 characters")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
    private String password;
}