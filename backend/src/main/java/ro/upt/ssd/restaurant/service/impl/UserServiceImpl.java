package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.exceptions.AccountAccessException;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.VerifiedToken;
import ro.upt.ssd.restaurant.service.UserService;

import java.time.Instant;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserRepository userRepository;

    @Override
    public User findOrCreate(VerifiedToken token) {
        User user = userRepository.findByFirebaseUid(token.uid())
                .orElseGet(() -> linkOrCreate(token));

        if (user.getStatus() == UserStatus.DISABLED) {
            throw new AccountAccessException("Account disabled");
        }
        return user;
    }

    private User linkOrCreate(VerifiedToken token) {
        if (token.email() == null) {
            throw new AccountAccessException("Firebase account has no email");
        }

        Optional<User> existingUser = userRepository.findByEmailIgnoreCase(token.email());
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (user.getFirebaseUid() != null) {
                throw new AccountAccessException("Email already linked to another sign-in method");
            }
            if (!token.emailVerified()) {
                throw new AccountAccessException("Verify your email to activate this staff account");
            }
            user.setFirebaseUid(token.uid());
            if (user.getName() == null) {
                user.setName(token.name());
            }
            return userRepository.save(user);
        }

        User newUser = User.builder()
                .firebaseUid(token.uid())
                .email(token.email().toLowerCase())
                .name(token.name())
                .role(Role.CLIENT)
                .status(UserStatus.ACTIVE)
                .banned(false)
                .createdAt(Instant.now())
                .build();
        return userRepository.save(newUser);
    }

    @Override
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }

    @Override
    public User updateProfile(Long id, User changes) {
        User userToUpdate = getById(id);
        userToUpdate.setName(changes.getName());
        userToUpdate.setPhoneNumber(changes.getPhoneNumber());
        return userRepository.save(userToUpdate);
    }
}
