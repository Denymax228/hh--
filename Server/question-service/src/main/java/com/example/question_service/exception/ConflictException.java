package com.example.question_service.exception;

import java.util.UUID;

public class ConflictException extends RuntimeException {

    private final UUID existingId;

    public ConflictException(String message) {
        this(message, null);
    }

    public ConflictException(String message, UUID existingId) {
        super(message);
        this.existingId = existingId;
    }

    public UUID getExistingId() {
        return existingId;
    }
}
