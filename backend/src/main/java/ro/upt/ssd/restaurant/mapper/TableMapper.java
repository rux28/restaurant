package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.TableStatus;

import java.util.function.Function;

public class TableMapper {
    public static final Function<RestaurantTable, TableDto> mapTableToDto = table -> mapTableToDto(table, null);

    // `reservation` = the confirmed booking holding this table now (or soon), or null.
    // A claimed table shows CLAIMED (its waiter serves the booked guests); otherwise a booking makes it RESERVED.
    public static TableDto mapTableToDto(RestaurantTable table, Reservation reservation) {
        User waiter = table.getClaimedBy();
        TableStatus status = waiter != null ? TableStatus.CLAIMED
                : reservation != null ? TableStatus.RESERVED
                : TableStatus.FREE;
        return TableDto.builder()
                .id(table.getId())
                .number(table.getNumber())
                .seats(table.getSeats())
                .area(table.getArea())
                .status(status)
                .claimedById(waiter == null ? null : waiter.getId())
                .claimedByName(waiter == null ? null : displayName(waiter))
                .claimedAt(table.getClaimedAt())
                .reservationTime(reservation == null ? null
                        : reservation.getStartTime().format(ReservationMapper.TIME_FORMAT))
                .reservationPartySize(reservation == null ? null : reservation.getPartySize())
                .reservationGuestName(reservation == null ? null : displayName(reservation.getUser()))
                .build();
    }

    public static String displayName(User user) {
        return user.getName() == null || user.getName().isBlank() ? user.getEmail() : user.getName();
    }
}
