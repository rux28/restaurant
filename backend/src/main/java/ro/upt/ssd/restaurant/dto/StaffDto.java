package ro.upt.ssd.restaurant.dto;

import lombok.*;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
public class StaffDto {
    private Long id;

    private String email;

    private String name;

    private String phoneNumber;

    private Role role;

    private UserStatus status;

    // false until the staff member signs in for the first time ("invite pending")
    private Boolean linked;

    private Instant createdAt;
}
