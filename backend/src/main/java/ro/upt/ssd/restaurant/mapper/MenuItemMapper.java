package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.MenuItemDto;
import ro.upt.ssd.restaurant.entity.MenuItem;

import java.util.Set;
import java.util.function.Function;

public class MenuItemMapper {
    public static final Function<MenuItem, MenuItemDto> mapMenuItemToDto = MenuItemMapper::mapMenuItemToDto;

    private static MenuItemDto mapMenuItemToDto(MenuItem item) {
        return MenuItemDto.builder()
                .id(item.getId())
                .name(item.getName())
                .description(item.getDescription())
                .price(item.getPrice())
                .category(item.getCategory())
                .dietaryTags(Set.copyOf(item.getDietaryTags()))
                .imageUrl(item.getImageUrl())
                .available(item.getAvailable())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }
}
