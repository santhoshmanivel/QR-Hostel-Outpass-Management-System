package com.hostel.outpass.service;

/** An error whose message is safe and useful to show to the user. */
public class BusinessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}
