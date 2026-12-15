// Must match app.reservations.max-days-ahead / max-party-size on the backend
export const MAX_DAYS_AHEAD = 60
export const MAX_PARTY_SIZE = 20

// "YYYY-MM-DD" in the browser's local time (what <input type="date"> uses)
export function toIsoDate(date) {
    const pad = (n) => String(n).padStart(2, '0')
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function addDays(isoDate, days) {
    const [y, m, d] = isoDate.split('-').map(Number)
    return toIsoDate(new Date(y, m - 1, d + days))
}

export function todayIso() {
    return toIsoDate(new Date())
}

// "Saturday, 20 December 2026"
export function formatLongDate(isoDate) {
    const [y, m, d] = isoDate.split('-').map(Number)
    return new Date(y, m - 1, d).toLocaleDateString('en-GB', {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric',
    })
}
