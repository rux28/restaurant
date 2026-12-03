package ro.upt.ssd.restaurant.dto;

import lombok.*;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.validator.ValidPhoneNumber;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
public class UserDto {
    private Long id;

    private String email;

    private String name;

    @ValidPhoneNumber
    private String phoneNumber;

    private Role role;

    private Boolean banned;
}
