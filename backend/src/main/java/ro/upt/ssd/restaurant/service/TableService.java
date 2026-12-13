package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.dto.TableRequest;
import ro.upt.ssd.restaurant.entity.RestaurantTable;

import java.util.List;

public interface TableService {
    List<RestaurantTable> getAllTables();

    RestaurantTable createTable(TableRequest request);

    RestaurantTable updateTable(Long id, TableRequest request);

    void deleteTable(Long id);

    RestaurantTable claimTable(Long waiterId, Long tableId);

    RestaurantTable releaseTable(Long waiterId, Long tableId);

    // Manager override, e.g. when a waiter forgot to release their tables
    RestaurantTable forceRelease(Long tableId);
}
