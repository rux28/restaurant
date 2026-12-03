package ro.upt.ssd.restaurant.security;

public record VerifiedToken(String uid, String email, boolean emailVerified, String name) {
}
