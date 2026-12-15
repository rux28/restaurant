// Must match the backend enums TableArea and TableStatus. Area order is the order shown on the floor plan.
export const TABLE_AREAS = ['INDOOR', 'TERRACE', 'BAR']

export const AREA_LABELS = {
    INDOOR: 'Indoor',
    TERRACE: 'Terrace',
    BAR: 'Bar',
}

// OCCUPIED and RESERVED come later, with dine-in orders and reservations
export const TABLE_STATUS_BADGES = {
    FREE: { bg: 'success', label: 'Free' },
    CLAIMED: { bg: 'secondary', label: 'Claimed' },
    OCCUPIED: { bg: 'danger', label: 'Occupied' },
    RESERVED: { bg: 'info', label: 'Reserved' },
}

// [[area, tables[]], ...] in floor order, tables sorted by number; empty areas left out
export function groupTablesByArea(tables) {
    return TABLE_AREAS.map((area) => [
        area,
        tables.filter((t) => t.area === area).sort((a, b) => a.number - b.number),
    ]).filter(([, areaTables]) => areaTables.length > 0)
}
