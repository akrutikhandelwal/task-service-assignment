package com.example.tasks.dto;

import static com.example.tasks.common.ValidationConstants.DESCRIPTION_MAX_LENGTH;
import static com.example.tasks.common.ValidationConstants.PRINTABLE_CHARS_OPTIONAL_PATTERN;
import static com.example.tasks.common.ValidationConstants.PRINTABLE_CHARS_PATTERN;
import static com.example.tasks.common.ValidationConstants.TITLE_MAX_LENGTH;
import static com.example.tasks.common.ValidationConstants.TITLE_MIN_LENGTH;

import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
        @Schema(description = "Task title. Must be between 3 and 255 characters. Only printable characters allowed.")
        @NotBlank
        @Size(min = TITLE_MIN_LENGTH, max = TITLE_MAX_LENGTH)
        @Pattern(regexp = PRINTABLE_CHARS_PATTERN, message = "Title contains invalid characters")
        String title,

        @Schema(description = "Optional task details. Omit or set null when no description is needed. Only printable characters allowed.")
        @Size(max = DESCRIPTION_MAX_LENGTH)
        @Pattern(regexp = PRINTABLE_CHARS_OPTIONAL_PATTERN, message = "Description contains invalid characters")
        String description,

        @Schema(description = "Task workflow state. Enum values are case-sensitive.")
        @NotNull TaskStatus status,

        @Schema(description = "Task priority. Enum values are case-sensitive.")
        @NotNull TaskPriority priority
) {
}
