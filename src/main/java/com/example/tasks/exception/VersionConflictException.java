package com.example.tasks.exception;

import java.util.UUID;

public class VersionConflictException extends RuntimeException {

    public VersionConflictException(UUID id, Long expectedVersion, Long actualVersion) {
        super("Task " + id + " has version " + actualVersion + ", but request used version " + expectedVersion);
    }
}
