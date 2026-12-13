package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import ro.upt.ssd.restaurant.enums.TableArea;

// Used to both create (POST) and update (PUT) a table
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class TableRequest {
    @NotNull(message = "Table number is required")
    @Min(value = 1, message = "Table number must be at least 1")
    @Max(value = 999, message = "Table number must be at most 999")
    private Integer number;

    @NotNull(message = "Seats are required")
    @Min(value = 1, message = "A table needs at least 1 seat")
    @Max(value = 30, message = "A table can have at most 30 seats")
    private Integer seats;

    @NotNull(message = "Area is required")
    private TableArea area;
}
