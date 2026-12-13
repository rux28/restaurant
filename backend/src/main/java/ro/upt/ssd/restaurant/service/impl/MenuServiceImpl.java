package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.dto.MenuItemRequest;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.exceptions.ConflictException;
import ro.upt.ssd.restaurant.repository.MenuItemRepository;
import ro.upt.ssd.restaurant.service.MenuService;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

@Service
public class MenuServiceImpl implements MenuService {
    // Categories are stored as text, so the database would sort them alphabetically; sort by enum order instead
    private static final Comparator<MenuItem> MENU_ORDER = Comparator
            .comparing(MenuItem::getCategory)
            .thenComparing(MenuItem::getName, String.CASE_INSENSITIVE_ORDER);

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Override
    public List<MenuItem> getAllItems() {
        return sortForMenu(menuItemRepository.findByArchivedFalse());
    }

    @Override
    public List<MenuItem> getVisibleItems() {
        return sortForMenu(menuItemRepository.findByArchivedFalseAndAvailableTrue());
    }

    @Override
    @Transactional
    public MenuItem createItem(MenuItemRequest request) {
        String name = request.getName().trim();
        if (menuItemRepository.existsByNameIgnoreCaseAndArchivedFalse(name)) {
            throw new ConflictException("A menu item with this name already exists");
        }

        Instant now = Instant.now();
        MenuItem item = MenuItem.builder()
                .available(request.getAvailable() == null || request.getAvailable())
                .archived(false)
                .createdAt(now)
                .build();
        applyRequest(item, request, name);
        item.setUpdatedAt(now);
        return menuItemRepository.save(item);
    }

    @Override
    @Transactional
    public MenuItem updateItem(Long id, MenuItemRequest request) {
        MenuItem item = getItem(id);
        String name = request.getName().trim();
        if (menuItemRepository.existsByNameIgnoreCaseAndArchivedFalseAndIdNot(name, id)) {
            throw new ConflictException("A menu item with this name already exists");
        }

        applyRequest(item, request, name);
        if (request.getAvailable() != null) {
            item.setAvailable(request.getAvailable());
        }
        item.setUpdatedAt(Instant.now());
        return menuItemRepository.save(item);
    }

    @Override
    @Transactional
    public MenuItem changeAvailability(Long id, boolean available) {
        MenuItem item = getItem(id);
        item.setAvailable(available);
        item.setUpdatedAt(Instant.now());
        return menuItemRepository.save(item);
    }

    @Override
    @Transactional
    public void deleteItem(Long id) {
        MenuItem item = getItem(id);
        item.setArchived(true);
        item.setAvailable(false);
        item.setUpdatedAt(Instant.now());
        menuItemRepository.save(item);
    }

    private List<MenuItem> sortForMenu(List<MenuItem> items) {
        return items.stream().sorted(MENU_ORDER).toList();
    }

    private MenuItem getItem(Long id) {
        return menuItemRepository.findByIdAndArchivedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("Menu item not found"));
    }

    private void applyRequest(MenuItem item, MenuItemRequest request, String trimmedName) {
        item.setName(trimmedName);
        item.setDescription(blankToNull(request.getDescription()));
        item.setPrice(request.getPrice());
        item.setCategory(request.getCategory());
        item.setDietaryTags(request.getDietaryTags() == null ? new HashSet<>() : new HashSet<>(request.getDietaryTags()));
        item.setImageUrl(blankToNull(request.getImageUrl()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
