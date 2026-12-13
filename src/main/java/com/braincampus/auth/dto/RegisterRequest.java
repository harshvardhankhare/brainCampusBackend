package com.braincampus.auth.dto;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "School name is required")
    @Size(max = 150, message = "School name cannot exceed 150 characters")
    private String schoolName;

    @NotBlank(message = "School code is required")
    @Size(min = 3, max = 50, message = "School code must be between 3 and 50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_-]+$",
        message = "School code can contain only letters, numbers, hyphens and underscores"
    )
    private String schoolCode;

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    private String firstName;

    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    @Size(max = 254, message = "Email cannot exceed 254 characters")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
    private String password;

    @Pattern(
        regexp = "^[0-9]{10}$",
        message = "Phone number must contain exactly 10 digits"
    )
    private String phone;
}