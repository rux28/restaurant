package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.MenuItemDto;
import ro.upt.ssd.restaurant.dto.PublicMenuItemDto;
import ro.upt.ssd.restaurant.entity.MenuItem;

import java.util.Set;
import java.util.function.Function;

public class MenuItemMapper {
    public static final Function<MenuItem, MenuItemDto> mapMenuItemToDto = MenuItemMapper::mapMenuItemToDto;

    public static final Function<MenuItem, PublicMenuItemDto> mapMenuItemToPublicDto =
            MenuItemMapper::mapMenuItemToPublicDto;

    private static PublicMenuItemDto mapMenuItemToPublicDto(MenuItem item) {
        return PublicMenuItemDto.builder()
                .id(item.getId())
                .name(item.getName())
                .description(item.getDescription())
                .price(item.getPrice())
                .category(item.getCategory())
                .dietaryTags(Set.copyOf(item.getDietaryTags()))
                .imageUrl(item.getImageUrl())
                .build();
    }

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
