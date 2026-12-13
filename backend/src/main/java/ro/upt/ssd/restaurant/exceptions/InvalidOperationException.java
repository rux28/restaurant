package ro.upt.ssd.restaurant.exceptions;

// The request is well-formed but not allowed (e.g. a manager demoting themselves) -> 400
public class InvalidOperationException extends RuntimeException {
    public InvalidOperationException(String message) {
        super(message);
    }
}