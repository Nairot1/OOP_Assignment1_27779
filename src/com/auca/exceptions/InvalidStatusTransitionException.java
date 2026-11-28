package com.auca.exceptions;

public class InvalidStatusTransitionException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public InvalidStatusTransitionException(String message) {
        super(message);
    }

    public InvalidStatusTransitionException(String message, int fieldIndex) {
        super(message, fieldIndex);
    }
}
