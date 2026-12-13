import api from './client'

// Manager-only endpoints (backend: MenuController, /api/manager/menu)

export async function getMenuItems() {
    const { data } = await api.get('/api/manager/menu')
    return data
}

export async function createMenuItem(item) {
    const { data } = await api.post('/api/manager/menu', item)
    return data
}

export async function updateMenuItem(id, item) {
    const { data } = await api.put(`/api/manager/menu/${id}`, item)
    return data
}

export async function changeMenuItemAvailability(id, available) {
    const { data } = await api.patch(`/api/manager/menu/${id}/availability`, { available })
    return data
}

export async function deleteMenuItem(id) {
    await api.delete(`/api/manager/menu/${id}`)
}
