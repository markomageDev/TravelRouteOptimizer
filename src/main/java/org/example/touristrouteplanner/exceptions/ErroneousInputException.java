package org.example.touristrouteplanner.exceptions;

public class ErroneousInputException extends RuntimeException {
    public ErroneousInputException(String message) {
        super(message);
    }
}
