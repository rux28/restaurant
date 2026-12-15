package ro.upt.ssd.restaurant.enums;

// Computed, not stored. OCCUPIED (active dine-in order) and RESERVED (reservation for the current slot)
// will be set once those features exist; for now a table is FREE or CLAIMED.
public enum TableStatus {
    FREE,
    CLAIMED,
    OCCUPIED,
    RESERVED
}
