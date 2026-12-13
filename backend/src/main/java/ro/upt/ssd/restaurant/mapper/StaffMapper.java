package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.StaffDto;
import ro.upt.ssd.restaurant.entity.User;

import java.util.function.Function;

public class StaffMapper {
    public static final Function<User, StaffDto> mapUserToStaffDto = StaffMapper::mapUserToStaffDto;

    private static StaffDto mapUserToStaffDto(User user) {
        return StaffDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .linked(user.getFirebaseUid() != null)
                .createdAt(user.getCreatedAt())
                .build();
    }
}
