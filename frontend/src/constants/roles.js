// bg = Bootstrap color (themed in index.css), text = badge text color for contrast
export const ROLE_BADGES = {
    CLIENT: { bg: 'light', text: 'dark' },
    WAITER: { bg: 'secondary', text: 'light' },
    MANAGER: { bg: 'primary', text: 'dark' },
}

// Roles a manager can give to staff. Must match the backend Role enum (everything except CLIENT).
export const STAFF_ROLES = ['WAITER', 'MANAGER']

export const ROLE_LABELS = {
    CLIENT: 'Client',
    WAITER: 'Waiter',
    MANAGER: 'Manager',
}