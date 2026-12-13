package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.TableStatus;

import java.util.function.Function;

public class TableMapper {
    public static final Function<RestaurantTable, TableDto> mapTableToDto = TableMapper::mapTableToDto;

    private static TableDto mapTableToDto(RestaurantTable table) {
        User waiter = table.getClaimedBy();
        return TableDto.builder()
                .id(table.getId())
                .number(table.getNumber())
                .seats(table.getSeats())
                .area(table.getArea())
                .status(waiter == null ? TableStatus.FREE : TableStatus.CLAIMED)
                .claimedById(waiter == null ? null : waiter.getId())
                .claimedByName(waiter == null ? null : displayName(waiter))
                .claimedAt(table.getClaimedAt())
                .build();
    }

    public static String displayName(User user) {
        return user.getName() == null || user.getName().isBlank() ? user.getEmail() : user.getName();
    }
}
