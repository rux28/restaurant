package ro.upt.ssd.restaurant.exceptions;

// The request clashes with existing data (e.g. the email is already in use) -> 409
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}