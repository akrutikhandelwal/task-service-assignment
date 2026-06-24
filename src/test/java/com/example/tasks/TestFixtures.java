package com.example.tasks;

import com.example.tasks.domain.Task;
import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import com.example.tasks.dto.TaskResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Shared test fixtures to avoid duplication across test classes.
 *
 * <p>Centralizing test data creation improves maintainability and ensures consistency.
 */
public final class TestFixtures {

    private static final Instant DEFAULT_TIMESTAMP = Instant.parse("2026-01-01T00:00:00Z");

    private TestFixtures() {
        throw new AssertionError("No instances for you!");
    }

    public static TaskResponse taskResponse(UUID id, Long version) {
        return new TaskResponse(
                id,
                "Task title",
                "body",
                TaskStatus.OPEN,
                TaskPriority.HIGH,
                DEFAULT_TIMESTAMP,
                DEFAULT_TIMESTAMP,
                version,
                "system",
                "system"
        );
    }

    public static TaskResponse taskResponse(UUID id, Long version, String title, TaskStatus status, TaskPriority priority) {
        return new TaskResponse(
                id,
                title,
                "body",
                status,
                priority,
                DEFAULT_TIMESTAMP,
                DEFAULT_TIMESTAMP,
                version,
                "system",
                "system"
        );
    }

    public static Task taskWithVersion(Long version) {
        Task task = new Task(UUID.randomUUID(), "Task title", "body", TaskStatus.OPEN, TaskPriority.HIGH);
        ReflectionTestUtils.setField(task, "version", version);
        ReflectionTestUtils.setField(task, "createdAt", DEFAULT_TIMESTAMP);
        ReflectionTestUtils.setField(task, "updatedAt", DEFAULT_TIMESTAMP);
        ReflectionTestUtils.setField(task, "createdBy", "system");
        ReflectionTestUtils.setField(task, "lastModifiedBy", "system");
        return task;
    }

    public static Task taskWithVersion(UUID id, Long version) {
        Task task = new Task(id, "Task title", "body", TaskStatus.OPEN, TaskPriority.HIGH);
        ReflectionTestUtils.setField(task, "version", version);
        ReflectionTestUtils.setField(task, "createdAt", DEFAULT_TIMESTAMP);
        ReflectionTestUtils.setField(task, "updatedAt", DEFAULT_TIMESTAMP);
        ReflectionTestUtils.setField(task, "createdBy", "system");
        ReflectionTestUtils.setField(task, "lastModifiedBy", "system");
        return task;
    }
}
