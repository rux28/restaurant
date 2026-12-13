package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.TableStatus;

import java.util.function.Function;

public class TableMapper {
    public static final Function<RestaurantTable, TableDto> mapTableToDto = table -> mapTableToDto(table, null, false);

    // `reservation` = the confirmed booking holding this table now (or soon), or null.
    // `occupied` = the table has an open dine-in order (guests are seated).
    // Order of precedence: OCCUPIED, then CLAIMED (its waiter serves any booked guests), then RESERVED, then FREE.
    public static TableDto mapTableToDto(RestaurantTable table, Reservation reservation, boolean occupied) {
        User waiter = table.getClaimedBy();
        TableStatus status = occupied ? TableStatus.OCCUPIED
                : waiter != null ? TableStatus.CLAIMED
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
