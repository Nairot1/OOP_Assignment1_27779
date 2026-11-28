package com.auca.exceptions;

public class InvalidTaxPeriodException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public InvalidTaxPeriodException(String message) {
        super(message);
    }

    public InvalidTaxPeriodException(String message, int fieldIndex) {
        super(message, fieldIndex);
    }
}
