package ro.upt.ssd.restaurant.dto;

import lombok.*;
import ro.upt.ssd.restaurant.enums.DietaryTag;
import ro.upt.ssd.restaurant.enums.MenuCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
public class MenuItemDto {
    private Long id;

    private String name;

    private String description;

    private BigDecimal price;

    private MenuCategory category;

    private Set<DietaryTag> dietaryTags;

    private String imageUrl;

    private Boolean available;

    private Instant createdAt;

    private Instant updatedAt;
}
