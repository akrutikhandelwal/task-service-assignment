package com.example.tasks.mapper;

import com.example.tasks.domain.Task;
import com.example.tasks.dto.CreateTaskRequest;
import com.example.tasks.dto.TaskResponse;
import com.example.tasks.dto.UpdateTaskRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TaskMapper {

    public Task toEntity(CreateTaskRequest request) {
        return new Task(UUID.randomUUID(), request.title(), request.description(), request.status(), request.priority());
    }

    public void updateEntity(Task task, UpdateTaskRequest request) {
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
    }

    public TaskResponse toResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getCreatedAt(),
                task.getUpdatedAt(),
                task.getVersion(),
                task.getCreatedBy(),
                task.getLastModifiedBy()
        );
    }
}
