package com.taylor.backend.exception;

public class TaskSchedulingException extends RuntimeException {
    public TaskSchedulingException(String message) {
        super(message);
    }

    public TaskSchedulingException(String message, Throwable cause) {
        super(message, cause);
    }
}
