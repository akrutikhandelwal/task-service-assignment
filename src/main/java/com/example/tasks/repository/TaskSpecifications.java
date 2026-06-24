package com.example.tasks.repository;

import com.example.tasks.domain.Task;
import com.example.tasks.domain.TaskPriority;
import com.example.tasks.domain.TaskStatus;
import org.springframework.data.jpa.domain.Specification;

public final class TaskSpecifications {

    private static final String FIELD_STATUS = "status";
    private static final String FIELD_PRIORITY = "priority";

    private TaskSpecifications() {
    }

    public static Specification<Task> hasStatus(TaskStatus status) {
        return status == null ? null : (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get(FIELD_STATUS), status);
    }

    public static Specification<Task> hasPriority(TaskPriority priority) {
        return priority == null ? null : (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get(FIELD_PRIORITY), priority);
    }
}
