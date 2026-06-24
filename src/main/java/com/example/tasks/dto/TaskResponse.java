package com.example.tasks.dto;

import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        Instant createdAt,
        Instant updatedAt,
        Long version,
        @Schema(description = "Username of the user who created this task")
        String createdBy,
        @Schema(description = "Username of the user who last modified this task")
        String lastModifiedBy
) {
}
