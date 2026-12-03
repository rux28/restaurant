package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.UserDto;
import ro.upt.ssd.restaurant.entity.User;

import java.util.function.Function;

public class UserMapper {
    public static final Function<User, UserDto> mapUserToUserDto = UserMapper::mapUserToUserDto;

    public static final Function<UserDto, User> mapUserDtoToUser = UserMapper::mapUserDtoToUser;

    private static User mapUserDtoToUser(UserDto userDto) {
        return User.builder()
                .name(userDto.getName())
                .phoneNumber(userDto.getPhoneNumber())
                .build();
    }

    private static UserDto mapUserToUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .banned(user.getBanned())
                .build();
    }
}
