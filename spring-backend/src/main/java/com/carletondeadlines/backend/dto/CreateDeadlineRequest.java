package com.carletondeadlines.backend.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

public record CreateDeadlineRequest(
        @NotEmpty String course,
        @NotEmpty String title,
        @NotEmpty @Pattern(regexp = "assignment|exam|midterm") String type,
        @NotEmpty String due_date
) {}