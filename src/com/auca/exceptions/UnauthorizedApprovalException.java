package com.auca.exceptions;

public class UnauthorizedApprovalException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public UnauthorizedApprovalException(String message) {
        super(message);
    }

    public UnauthorizedApprovalException(String message, int fieldIndex) {
        super(message, fieldIndex);
    }
}
