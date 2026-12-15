package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.dto.TableRequest;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface TableService {
    List<RestaurantTable> getAllTables();

    // Table id -> the confirmed booking holding that table now or within the next 30 minutes
    Map<Long, Reservation> getCurrentReservations();

    // Ids of tables with an open dine-in order
    Set<Long> getOccupiedTableIds();

    RestaurantTable createTable(TableRequest request);

    RestaurantTable updateTable(Long id, TableRequest request);

    void deleteTable(Long id);

    RestaurantTable claimTable(Long waiterId, Long tableId);

    RestaurantTable releaseTable(Long waiterId, Long tableId);

    // Manager override, e.g. when a waiter forgot to release their tables
    RestaurantTable forceRelease(Long tableId);
}
