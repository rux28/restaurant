package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.upt.ssd.restaurant.dto.PublicMenuItemDto;
import ro.upt.ssd.restaurant.mapper.MenuItemMapper;
import ro.upt.ssd.restaurant.service.MenuService;

import java.util.List;

// UC-1 Browse the menu. No login needed: SecurityConfig permits /api/public/**
@RestController
@RequestMapping("/api/public/menu")
public class PublicMenuController {
    @Autowired
    private MenuService menuService;

    // Available items only, sorted by category (menu order) then name. Filtering is done in the browser.
    @GetMapping
    public ResponseEntity<?> getMenu() {
        List<PublicMenuItemDto> items = menuService.getVisibleItems().stream()
                .map(MenuItemMapper.mapMenuItemToPublicDto)
                .toList();
        return ResponseEntity.ok(items);
    }
}
