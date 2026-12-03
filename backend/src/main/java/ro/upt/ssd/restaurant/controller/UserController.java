package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.UserDto;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.mapper.UserMapper;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {
    @Autowired
    private UserService userService;

    // The frontend calls this right after login to find out the user's role
    @GetMapping("/me")
    public ResponseEntity<?> getMe(@AuthenticationPrincipal AuthUser authUser) {
        User user = userService.getById(authUser.id());
        UserDto userDto = UserMapper.mapUserToUserDto.apply(user);
        return ResponseEntity.ok(userDto);
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateMe(@AuthenticationPrincipal AuthUser authUser,
                                      @Validated @RequestBody UserDto userDto) {
        User changes = UserMapper.mapUserDtoToUser.apply(userDto);
        User updatedUser = userService.updateProfile(authUser.id(), changes);
        UserDto updatedUserDto = UserMapper.mapUserToUserDto.apply(updatedUser);
        return ResponseEntity.ok(updatedUserDto);
    }
}
