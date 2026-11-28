package com.auca.exceptions;

public class OverpaymentException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public OverpaymentException(String message) {
        super(message);
    }

    public OverpaymentException(String message, int fieldIndex) {
        super(message, fieldIndex);
    }
}
