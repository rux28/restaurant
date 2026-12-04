package ro.upt.ssd.restaurant.exceptions;

// The token is valid, but this account may not use the app -> 403
public class AccountAccessException extends RuntimeException {
    public AccountAccessException(String message) {
        super(message);
    }
}
