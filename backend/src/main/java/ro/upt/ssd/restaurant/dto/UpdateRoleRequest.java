package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import ro.upt.ssd.restaurant.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class UpdateRoleRequest {
    @NotNull(message = "Role is required")
    private Role role;
}
