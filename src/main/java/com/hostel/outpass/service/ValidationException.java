package com.hostel.outpass.service;

import java.util.List;

/** Several field-level validation messages. */
public class ValidationException extends BusinessException {
    private static final long serialVersionUID = 1L;
    private final transient List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join(" ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
