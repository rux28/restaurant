package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.dto.MenuItemRequest;
import ro.upt.ssd.restaurant.entity.MenuItem;

import java.util.List;

public interface MenuService {
    List<MenuItem> getAllItems();

    // Items clients can see and order: not deleted and available
    List<MenuItem> getVisibleItems();

    MenuItem createItem(MenuItemRequest request);

    MenuItem updateItem(Long id, MenuItemRequest request);

    MenuItem changeAvailability(Long id, boolean available);

    void deleteItem(Long id);
}
