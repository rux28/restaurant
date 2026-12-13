package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import ro.upt.ssd.restaurant.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class CreateStaffRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Wrong email format")
    private String email;

    private String name;

    // Must be a staff role; CLIENT is rejected in StaffServiceImpl
    @NotNull(message = "Role is required")
    private Role role;
}
