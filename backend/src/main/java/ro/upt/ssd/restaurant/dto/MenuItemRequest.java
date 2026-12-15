package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.DietaryTag;
import ro.upt.ssd.restaurant.enums.MenuCategory;

import java.math.BigDecimal;
import java.util.Set;

// Used to both create (POST) and fully update (PUT) a menu item
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class MenuItemRequest {
    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;

    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    @Digits(integer = 6, fraction = 2, message = "Price must have at most 2 decimals")
    private BigDecimal price;

    @NotNull(message = "Category is required")
    private MenuCategory category;

    private Set<DietaryTag> dietaryTags;

    @Size(max = 500, message = "Image URL must be at most 500 characters")
    @Pattern(regexp = "^(https?://.+)?$", message = "Image URL must start with http:// or https://")
    private String imageUrl;

    // Defaults to true when creating
    private Boolean available;
}
