// Must match the backend enums MenuCategory and DietaryTag. Category order is the order shown on the menu.
export const MENU_CATEGORIES = ['STARTER', 'SOUP', 'MAIN', 'SIDE', 'DESSERT', 'DRINK']

export const CATEGORY_LABELS = {
    STARTER: 'Starters',
    SOUP: 'Soups',
    MAIN: 'Main courses',
    SIDE: 'Sides',
    DESSERT: 'Desserts',
    DRINK: 'Drinks',
}

export const DIETARY_TAGS = ['VEGETARIAN', 'VEGAN', 'GLUTEN_FREE', 'DAIRY_FREE', 'NUT_FREE', 'SPICY']

export const DIETARY_TAG_LABELS = {
    VEGETARIAN: 'Vegetarian',
    VEGAN: 'Vegan',
    GLUTEN_FREE: 'Gluten-free',
    DAIRY_FREE: 'Dairy-free',
    NUT_FREE: 'Nut-free',
    SPICY: 'Spicy',
}

const priceFormat = new Intl.NumberFormat('ro-RO', { style: 'currency', currency: 'RON' })

export function formatPrice(price) {
    return priceFormat.format(Number(price))
}
