package ro.upt.ssd.restaurant.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;

// Every bookable time on a date for a party size, and whether a table is free then
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class AvailabilityDto {
    private LocalDate date;

    private Integer partySize;

    private List<Slot> slots;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    public static class Slot {
        // "HH:mm"
        private String time;

        private Boolean available;
    }
}
