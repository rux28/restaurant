package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import ro.upt.ssd.restaurant.enums.UserStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class UpdateStatusRequest {
    @NotNull(message = "Status is required")
    private UserStatus status;
}
