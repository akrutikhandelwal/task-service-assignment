package com.example.tasks.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import com.example.tasks.dto.CreateTaskRequest;
import com.example.tasks.dto.TaskResponse;
import com.example.tasks.dto.UpdateTaskRequest;
import com.example.tasks.repository.TaskRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private TaskRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void createAndGetTaskRoundTrip() {
        ResponseEntity<TaskResponse> created = createTask("Write API", TaskStatus.OPEN, TaskPriority.HIGH);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getHeaders().getLocation()).isNotNull();
        assertThat(created.getBody()).isNotNull();
        assertThat(created.getBody().version()).isEqualTo(0L);

        ResponseEntity<TaskResponse> found = restTemplate.getForEntity("/tasks/" + created.getBody().id(), TaskResponse.class);

        assertThat(found.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(found.getBody()).isEqualTo(created.getBody());
    }

    @Test
    void updateRejectsStaleVersion() {
        TaskResponse created = createTask("Read task", TaskStatus.OPEN, TaskPriority.MEDIUM).getBody();

        UpdateTaskRequest firstUpdate = new UpdateTaskRequest(
                "Read task updated",
                "first update",
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                created.version()
        );
        ResponseEntity<TaskResponse> updated = restTemplate.exchange(
                "/tasks/{id}",
                HttpMethod.PUT,
                new HttpEntity<>(firstUpdate),
                TaskResponse.class,
                created.id()
        );
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().version()).isEqualTo(1L);

        UpdateTaskRequest staleUpdate = new UpdateTaskRequest(
                "Read task stale",
                null,
                TaskStatus.DONE,
                TaskPriority.LOW,
                created.version()
        );
        ResponseEntity<JsonNode> stale = restTemplate.exchange(
                "/tasks/{id}",
                HttpMethod.PUT,
                new HttpEntity<>(staleUpdate),
                JsonNode.class,
                created.id()
        );

        assertThat(stale.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(stale.getBody().get("title").asText()).isEqualTo("Version conflict");
    }

    @Test
    void deleteRemovesTaskAndMissingGetReturns404() {
        TaskResponse created = createTask("Delete task", TaskStatus.OPEN, TaskPriority.LOW).getBody();

        ResponseEntity<Void> deleted = restTemplate.exchange(
                "/tasks/{id}",
                HttpMethod.DELETE,
                HttpEntity.EMPTY,
                Void.class,
                created.id()
        );

        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        ResponseEntity<JsonNode> found = restTemplate.getForEntity("/tasks/" + created.id(), JsonNode.class);
        assertThat(found.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listSupportsCombinedFilters() {
        createTask("Open high", TaskStatus.OPEN, TaskPriority.HIGH);
        createTask("Open low", TaskStatus.OPEN, TaskPriority.LOW);
        createTask("Done high", TaskStatus.DONE, TaskPriority.HIGH);

        ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                "/tasks?status=OPEN&priority=HIGH",
                JsonNode.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode content = response.getBody().get("content");
        assertThat(content).hasSize(1);
        assertThat(content.get(0).get("title").asText()).isEqualTo("Open high");
        assertThat(response.getBody().get("totalElements").asLong()).isEqualTo(1L);
    }

    @Test
    void listSupportsPagination() {
        createTask("Task one", TaskStatus.OPEN, TaskPriority.HIGH);
        createTask("Task two", TaskStatus.OPEN, TaskPriority.HIGH);
        createTask("Task three", TaskStatus.OPEN, TaskPriority.HIGH);

        ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                "/tasks?page=0&size=2&sort=title,asc",
                JsonNode.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("content")).hasSize(2);
        assertThat(response.getBody().get("page").asInt()).isEqualTo(0);
        assertThat(response.getBody().get("size").asInt()).isEqualTo(2);
        assertThat(response.getBody().get("totalElements").asLong()).isEqualTo(3L);
        assertThat(response.getBody().get("totalPages").asInt()).isEqualTo(2);
    }

    @Test
    void badEnumFilterReturns400ProblemDetail() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/tasks?priority=urgent", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("title").asText()).isEqualTo("Invalid request parameter");
    }

    private ResponseEntity<TaskResponse> createTask(String title, TaskStatus status, TaskPriority priority) {
        CreateTaskRequest request = new CreateTaskRequest(title, "description", status, priority);
        return restTemplate.exchange(
                "/tasks",
                HttpMethod.POST,
                new HttpEntity<>(request),
                TaskResponse.class
        );
    }
}
