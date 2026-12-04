package ro.upt.ssd.restaurant.exceptions;

// The Firebase token is missing, fake or expired -> 401
public class InvalidTokenException extends RuntimeException{
    public InvalidTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
