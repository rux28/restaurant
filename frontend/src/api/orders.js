import api from './client'

// A table's dine-in order, for the waiter who claimed it (backend: OrderController)
const base = (tableId) => `/api/waiter/tables/${tableId}/order`

// Returns an empty order (id null, no items) if nothing was ordered yet
export async function getOrder(tableId) {
    const { data } = await api.get(base(tableId))
    return data
}

export async function addOrderItem(tableId, { menuItemId, quantity = 1, notes = null }) {
    const { data } = await api.post(`${base(tableId)}/items`, { menuItemId, quantity, notes })
    return data
}

export async function updateOrderItem(tableId, itemId, { quantity, notes }) {
    const { data } = await api.patch(`${base(tableId)}/items/${itemId}`, { quantity, notes })
    return data
}

export async function removeOrderItem(tableId, itemId) {
    const { data } = await api.delete(`${base(tableId)}/items/${itemId}`)
    return data
}

export async function sendOrderToKitchen(tableId) {
    const { data } = await api.post(`${base(tableId)}/send`)
    return data
}

export async function settleOrder(tableId, request) {
    const { data } = await api.post(`${base(tableId)}/settlement`, request)
    return data
}
