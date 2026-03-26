package com.lotty.exception;

public class InvalidExperimentStateException extends RuntimeException {
    public InvalidExperimentStateException(String message) {
        super(message);
    }
}
