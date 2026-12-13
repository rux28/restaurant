import api from './client'

// Booking a table, for any signed-in user (backend: ReservationController, /api/reservations)

export async function getAvailability(date, partySize) {
    const { data } = await api.get('/api/reservations/availability', { params: { date, partySize } })
    return data
}

export async function createReservation({ date, time, partySize, notes }) {
    const { data } = await api.post('/api/reservations', { date, time, partySize, notes })
    return data
}

export async function getMyReservations() {
    const { data } = await api.get('/api/reservations/mine')
    return data
}

export async function cancelReservation(id) {
    const { data } = await api.post(`/api/reservations/${id}/cancel`)
    return data
}

// The day's bookings for waiters and managers (backend: StaffReservationController, /api/waiter/reservations)
export async function getReservationsForDate(date) {
    const { data } = await api.get('/api/waiter/reservations', { params: { date } })
    return data
}
