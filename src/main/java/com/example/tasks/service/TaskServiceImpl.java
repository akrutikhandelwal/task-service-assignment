package com.example.tasks.service;

import com.example.tasks.domain.Task;
import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import com.example.tasks.dto.CreateTaskRequest;
import com.example.tasks.dto.PageResponse;
import com.example.tasks.dto.TaskResponse;
import com.example.tasks.dto.UpdateTaskRequest;
import com.example.tasks.exception.TaskNotFoundException;
import com.example.tasks.exception.VersionConflictException;
import com.example.tasks.mapper.TaskMapper;
import com.example.tasks.repository.TaskRepository;
import com.example.tasks.repository.TaskSpecifications;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskServiceImpl implements TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskServiceImpl.class);

    private final TaskRepository repository;
    private final TaskMapper mapper;

    public TaskServiceImpl(TaskRepository repository, TaskMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public TaskResponse create(CreateTaskRequest request) {
        log.info("Creating task: title='{}', status={}, priority={}",
                request.title(), request.status(), request.priority());
        TaskResponse response = mapper.toResponse(repository.saveAndFlush(mapper.toEntity(request)));
        log.info("Created task: id={}, version={}", response.id(), response.version());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getById(UUID id) {
        log.debug("Fetching task: id={}", id);
        return mapper.toResponse(findTask(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> list(TaskStatus status, TaskPriority priority, Pageable pageable) {
        log.debug("Listing tasks: status={}, priority={}, page={}, size={}",
                status, priority, pageable.getPageNumber(), pageable.getPageSize());
        Specification<Task> specification = Specification
                .where(TaskSpecifications.hasStatus(status))
                .and(TaskSpecifications.hasPriority(priority));

        PageResponse<TaskResponse> response = PageResponse.from(repository.findAll(specification, pageable).map(mapper::toResponse));
        log.debug("Found {} tasks (total: {})", response.content().size(), response.totalElements());
        return response;
    }

    @Override
    @Transactional
    public TaskResponse update(UUID id, UpdateTaskRequest request) {
        log.info("Updating task: id={}, requestVersion={}", id, request.version());
        Task task = findTask(id);

        if (!task.getVersion().equals(request.version())) {
            log.warn("Version conflict detected: id={}, requestVersion={}, actualVersion={}",
                    id, request.version(), task.getVersion());
            throw new VersionConflictException(id, request.version(), task.getVersion());
        }

        mapper.updateEntity(task, request);
        TaskResponse response = mapper.toResponse(repository.saveAndFlush(task));
        log.info("Updated task: id={}, newVersion={}, status={}, priority={}",
                response.id(), response.version(), response.status(), response.priority());
        return response;
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        log.warn("Deleting task: id={}", id);
        if (!repository.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        repository.deleteById(id);
        log.info("Deleted task: id={}", id);
    }

    private Task findTask(UUID id) {
        return repository.findById(id).orElseThrow(() -> {
            log.debug("Task not found: id={}", id);
            return new TaskNotFoundException(id);
        });
    }
}
