package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.MenuItemDto;
import ro.upt.ssd.restaurant.dto.MenuItemRequest;
import ro.upt.ssd.restaurant.dto.UpdateAvailabilityRequest;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.mapper.MenuItemMapper;
import ro.upt.ssd.restaurant.service.MenuService;

import java.util.List;

// Menu management. Only managers get here: SecurityConfig restricts /api/manager/** to ROLE_MANAGER
@RestController
@RequestMapping("/api/manager/menu")
public class MenuController {
    @Autowired
    private MenuService menuService;

    // Every non-deleted item, including unavailable ones
    @GetMapping
    public ResponseEntity<?> getAllItems() {
        List<MenuItemDto> items = menuService.getAllItems().stream()
                .map(MenuItemMapper.mapMenuItemToDto)
                .toList();
        return ResponseEntity.ok(items);
    }

    @PostMapping
    public ResponseEntity<?> createItem(@Validated @RequestBody MenuItemRequest request) {
        MenuItem created = menuService.createItem(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(MenuItemMapper.mapMenuItemToDto.apply(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateItem(@PathVariable Long id, @Validated @RequestBody MenuItemRequest request) {
        MenuItem updated = menuService.updateItem(id, request);
        return ResponseEntity.ok(MenuItemMapper.mapMenuItemToDto.apply(updated));
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<?> changeAvailability(@PathVariable Long id,
                                                @Validated @RequestBody UpdateAvailabilityRequest request) {
        MenuItem updated = menuService.changeAvailability(id, request.getAvailable());
        return ResponseEntity.ok(MenuItemMapper.mapMenuItemToDto.apply(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id) {
        menuService.deleteItem(id);
        return ResponseEntity.noContent().build();
    }
}
