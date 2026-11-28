package com.auca.exceptions;

public class PrerequisiteMissingException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public PrerequisiteMissingException(String message) {
        super(message);
    }

    public PrerequisiteMissingException(String message, int fieldIndex) {
        super(message, fieldIndex);
    }
}
