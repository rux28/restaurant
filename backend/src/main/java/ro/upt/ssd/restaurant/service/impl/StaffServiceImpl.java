package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.exceptions.ConflictException;
import ro.upt.ssd.restaurant.exceptions.InvalidOperationException;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.service.StaffService;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Service
public class StaffServiceImpl implements StaffService {
    // Every role except CLIENT counts as staff, so a new role (e.g. KITCHEN) works without changes here
    private static final List<Role> STAFF_ROLES = Arrays.stream(Role.values())
            .filter(role -> role != Role.CLIENT)
            .toList();

    @Autowired
    private UserRepository userRepository;

    @Override
    public List<User> getAllStaff() {
        return userRepository.findByRoleInOrderByNameAscEmailAsc(STAFF_ROLES);
    }

    @Override
    @Transactional
    public User createStaff(String email, String name, Role role) {
        requireStaffRole(role);
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ConflictException("Email already in use");
        }

        // No Firebase UID yet: UserServiceImpl links it on the staff member's first verified login
        User staff = User.builder()
                .email(normalizedEmail)
                .name(name == null || name.isBlank() ? null : name.trim())
                .role(role)
                .status(UserStatus.ACTIVE)
                .banned(false)
                .createdAt(Instant.now())
                .build();
        return userRepository.save(staff);
    }

    @Override
    @Transactional
    public User changeRole(Long managerId, Long staffId, Role newRole) {
        requireStaffRole(newRole);
        requireNotSelf(managerId, staffId, "You cannot change your own role");
        User staff = getStaff(staffId);
        staff.setRole(newRole);
        return userRepository.save(staff);
    }

    @Override
    @Transactional
    public User changeStatus(Long managerId, Long staffId, UserStatus newStatus) {
        requireNotSelf(managerId, staffId, "You cannot disable your own account");
        User staff = getStaff(staffId);
        staff.setStatus(newStatus);
        return userRepository.save(staff);
    }

    private User getStaff(Long staffId) {
        return userRepository.findById(staffId)
                .filter(user -> STAFF_ROLES.contains(user.getRole()))
                .orElseThrow(() -> new EntityNotFoundException("Staff member not found"));
    }

    private void requireStaffRole(Role role) {
        if (!STAFF_ROLES.contains(role)) {
            throw new InvalidOperationException("Role must be one of " + STAFF_ROLES);
        }
    }

    // The acting manager can never demote or disable themselves, so at least one active manager always remains
    private void requireNotSelf(Long managerId, Long staffId, String message) {
        if (managerId.equals(staffId)) {
            throw new InvalidOperationException(message);
        }
    }
}
