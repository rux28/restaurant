package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.security.VerifiedToken;

public interface UserService {
    User findOrCreate(VerifiedToken token);

    User getById(Long id);

    User updateProfile(Long id, User changes);
}
