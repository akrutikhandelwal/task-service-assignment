package com.example.tasks.web;

import static com.example.tasks.TestFixtures.taskResponse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import com.example.tasks.dto.PageResponse;
import com.example.tasks.exception.TaskNotFoundException;
import com.example.tasks.exception.VersionConflictException;
import com.example.tasks.service.TaskService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService service;

    @Test
    void createReturns201AndLocation() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.create(any())).thenReturn(taskResponse(id, 0L));

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Write tests",
                                  "description": "Cover web layer",
                                  "status": "OPEN",
                                  "priority": "HIGH"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/tasks/" + id)))
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void validationErrorsUseProblemJson() throws Exception {
        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "No",
                                  "status": "OPEN",
                                  "priority": "HIGH"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void tooLongTitleReturns400ProblemJsonBeforeDatabase() throws Exception {
        String longTitle = "a".repeat(256);

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "status": "OPEN",
                                  "priority": "HIGH"
                                }
                                """.formatted(longTitle)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void tooLongDescriptionReturns400ProblemJsonBeforeDatabase() throws Exception {
        String longDescription = "a".repeat(10_001);

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Write tests",
                                  "description": "%s",
                                  "status": "OPEN",
                                  "priority": "HIGH"
                                }
                                """.formatted(longDescription)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.description").exists());
    }

    @Test
    void badEnumInBodyReturns400ProblemJson() throws Exception {
        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Write tests",
                                  "status": "open",
                                  "priority": "HIGH"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request body"));
    }

    @Test
    void getMissingTaskReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.getById(id)).thenThrow(new TaskNotFoundException(id));

        mockMvc.perform(get("/tasks/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Task not found"));
    }

    @Test
    void listRejectsBadEnumCaseSensitively() throws Exception {
        mockMvc.perform(get("/tasks?status=open"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request parameter"));
    }

    @Test
    void listReturnsSlimPageResponse() throws Exception {
        when(service.list(eq(TaskStatus.OPEN), eq(TaskPriority.HIGH), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(taskResponse(UUID.randomUUID(), 0L)), 0, 20, 1, 1));

        mockMvc.perform(get("/tasks?status=OPEN&priority=HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void listCapsRequestedPageSize() throws Exception {
        when(service.list(any(), any(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 200, 0, 0));

        mockMvc.perform(get("/tasks?size=1000000"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(service).list(any(), any(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(200);
    }

    @Test
    void listRejectsZeroPageSizeWithProblemJson() throws Exception {
        mockMvc.perform(get("/tasks?size=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request parameter"))
                .andExpect(jsonPath("$.detail").value(containsString("Page size")));

        verify(service, never()).list(any(), any(), any(Pageable.class));
    }

    @Test
    void listRejectsUnsupportedSortField() throws Exception {
        mockMvc.perform(get("/tasks?sort=description,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid sort parameter"))
                .andExpect(jsonPath("$.detail").value(containsString("Sorting by 'description' is not supported")));

        verify(service, never()).list(any(), any(), any(Pageable.class));
    }

    @Test
    void listAllowsIndexedSortField() throws Exception {
        when(service.list(any(), any(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/tasks?sort=priority,desc"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(service).list(any(), any(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("priority")).isNotNull();
    }

    @Test
    void updateConflictReturns409() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(eq(id), any())).thenThrow(new VersionConflictException(id, 1L, 2L));

        mockMvc.perform(put("/tasks/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated task",
                                  "description": null,
                                  "status": "DONE",
                                  "priority": "LOW",
                                  "version": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Version conflict"));
    }

    @Test
    void updateFlushTimeOptimisticLockFailureReturnsGeneric409() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(eq(id), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException("Task", id));

        mockMvc.perform(put("/tasks/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated task",
                                  "description": null,
                                  "status": "DONE",
                                  "priority": "LOW",
                                  "version": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Version conflict"))
                .andExpect(jsonPath("$.detail").value("Task was updated by another request. Fetch the latest version and retry."));
    }

    @Test
    void unexpectedExceptionReturnsGenericProblemJson() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.getById(id)).thenThrow(new IllegalStateException("database password leaked"));

        mockMvc.perform(get("/tasks/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Internal server error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }

    @Test
    void deleteMissingTaskReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new TaskNotFoundException(id)).when(service).delete(id);

        mockMvc.perform(delete("/tasks/{id}", id))
                .andExpect(status().isNotFound());
    }
}
