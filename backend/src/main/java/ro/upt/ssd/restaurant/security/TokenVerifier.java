package ro.upt.ssd.restaurant.security;

public interface TokenVerifier {
    VerifiedToken verify(String idToken);
}
