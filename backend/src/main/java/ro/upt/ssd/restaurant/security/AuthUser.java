package ro.upt.ssd.restaurant.security;

import ro.upt.ssd.restaurant.enums.Role;

public record AuthUser(Long id, String firebaseUid, String email, Role role) {
}
