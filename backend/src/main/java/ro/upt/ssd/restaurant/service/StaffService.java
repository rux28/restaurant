package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;

import java.util.List;

public interface StaffService {
    List<User> getAllStaff();

    User createStaff(String email, String name, Role role);

    User changeRole(Long managerId, Long staffId, Role newRole);

    User changeStatus(Long managerId, Long staffId, UserStatus newStatus);
}
