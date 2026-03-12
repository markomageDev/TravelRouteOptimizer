package org.example.touristrouteplanner.exceptions;

public class AuthenticationFailedException extends RuntimeException {
      public AuthenticationFailedException(String message) {
        super(message);
      }
}
