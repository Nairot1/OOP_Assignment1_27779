package com.auca.exceptions;

public class RecordNotFoundException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public RecordNotFoundException(String message) {
        super(message);
    }

    public RecordNotFoundException(String message, int fieldIndex) {
        super(message, fieldIndex);
    }
}
