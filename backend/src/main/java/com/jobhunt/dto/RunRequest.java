package com.jobhunt.dto;

import jakarta.validation.constraints.*;

public record RunRequest(
        @NotBlank(message = "Enter a role to search for") @Size(max = 100) String role,
        @NotBlank(message = "Enter a location") @Size(max = 100) String location,
        @Min(0) @Max(5) int maxYears) {}
