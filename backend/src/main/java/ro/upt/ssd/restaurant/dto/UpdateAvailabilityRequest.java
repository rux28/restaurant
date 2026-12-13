package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class UpdateAvailabilityRequest {
    @NotNull(message = "Available is required")
    private Boolean available;
}
