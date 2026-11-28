package com.auca.exceptions;

/**
 * Base checked exception for every business/validation failure in TAMS.
 * The optional field index lets a workflow re-prompt ONLY the invalid field.
 */
public class ValidationException extends Exception {
    private static final long serialVersionUID = 1L;
    private int fieldIndex;

    public ValidationException(String message) {
        this(message, -1);
    }

    public ValidationException(String message, int fieldIndex) {
        super(message);
        this.fieldIndex = fieldIndex;
    }

    /** 1-based form field number that caused the error, or -1 when unknown. */
    public int getFieldIndex() {
        return fieldIndex;
    }

    public void setFieldIndex(int fieldIndex) {
        this.fieldIndex = fieldIndex;
    }
}
