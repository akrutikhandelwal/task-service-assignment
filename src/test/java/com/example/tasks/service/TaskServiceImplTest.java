package com.example.tasks.service;

import static com.example.tasks.TestFixtures.taskResponse;
import static com.example.tasks.TestFixtures.taskWithVersion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.tasks.domain.Task;
import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import com.example.tasks.dto.CreateTaskRequest;
import com.example.tasks.dto.TaskResponse;
import com.example.tasks.dto.UpdateTaskRequest;
import com.example.tasks.exception.TaskNotFoundException;
import com.example.tasks.exception.VersionConflictException;
import com.example.tasks.mapper.TaskMapper;
import com.example.tasks.repository.TaskRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository repository;

    @Mock
    private TaskMapper mapper;

    @InjectMocks
    private TaskServiceImpl service;

    @Test
    void getByIdThrowsWhenTaskDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void listComposesStatusAndPriorityFilters() {
        Task task = taskWithVersion(1L);
        TaskResponse response = taskResponse(task.getId(), 1L);
        when(repository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(java.util.List.of(task), PageRequest.of(0, 10), 1));
        when(mapper.toResponse(task)).thenReturn(response);

        var page = service.list(TaskStatus.OPEN, TaskPriority.HIGH, PageRequest.of(0, 10));

        assertThat(page.content()).containsExactly(response);
        ArgumentCaptor<Specification<Task>> captor = ArgumentCaptor.forClass(Specification.class);
        verify(repository).findAll(captor.capture(), any(PageRequest.class));
        assertThat(captor.getValue()).isNotNull();
    }

    @Test
    void updateRejectsStaleClientVersion() {
        UUID id = UUID.randomUUID();
        Task task = taskWithVersion(4L);
        when(repository.findById(id)).thenReturn(Optional.of(task));

        var request = new UpdateTaskRequest("Updated task", null, TaskStatus.DONE, TaskPriority.LOW, 3L);

        assertThatThrownBy(() -> service.update(id, request))
                .isInstanceOf(VersionConflictException.class);
    }

    @Test
    void deleteThrowsWhenTaskDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void createMapsAndSavesTask() {
        var request = new CreateTaskRequest("New task", "body", TaskStatus.OPEN, TaskPriority.MEDIUM);
        Task task = taskWithVersion(0L);
        TaskResponse response = taskResponse(task.getId(), 0L);
        when(mapper.toEntity(request)).thenReturn(task);
        when(repository.saveAndFlush(task)).thenReturn(task);
        when(mapper.toResponse(task)).thenReturn(response);

        assertThat(service.create(request)).isEqualTo(response);
    }
}
