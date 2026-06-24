package com.example.tasks.service;

import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import com.example.tasks.dto.CreateTaskRequest;
import com.example.tasks.dto.PageResponse;
import com.example.tasks.dto.TaskResponse;
import com.example.tasks.dto.UpdateTaskRequest;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface TaskService {

    TaskResponse create(CreateTaskRequest request);

    TaskResponse getById(UUID id);

    PageResponse<TaskResponse> list(TaskStatus status, TaskPriority priority, Pageable pageable);

    TaskResponse update(UUID id, UpdateTaskRequest request);

    void delete(UUID id);
}
