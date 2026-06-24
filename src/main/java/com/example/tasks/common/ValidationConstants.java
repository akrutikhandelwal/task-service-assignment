package com.example.tasks.common;

/**
 * Centralized validation constants for task fields.
 *
 * <p>Using constants instead of magic numbers improves maintainability and ensures
 * consistency between validation rules, database constraints, and documentation.
 */
public final class ValidationConstants {

    // Task title constraints
    public static final int TITLE_MIN_LENGTH = 3;
    public static final int TITLE_MAX_LENGTH = 255;

    // Task description constraints
    public static final int DESCRIPTION_MAX_LENGTH = 10_000;

    // Pagination defaults
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 200;

    // Validation patterns
    public static final String PRINTABLE_CHARS_PATTERN = "^[\\p{Print}\\p{Space}]+$";
    public static final String PRINTABLE_CHARS_OPTIONAL_PATTERN = "^[\\p{Print}\\p{Space}]*$";

    private ValidationConstants() {
        throw new AssertionError("No instances for you!");
    }
}
