package com.example.tasks.exception;

import java.util.Set;

public class InvalidSortException extends RuntimeException {

    public InvalidSortException(String field, Set<String> allowedFields) {
        super("Sorting by '%s' is not supported. Allowed sort fields: %s".formatted(field, allowedFields));
    }
}
