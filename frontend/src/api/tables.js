import api from './client'

// Manager-only table management (backend: TableController, /api/manager/tables)

export async function getTables() {
    const { data } = await api.get('/api/manager/tables')
    return data
}

export async function createTable({ number, seats, area }) {
    const { data } = await api.post('/api/manager/tables', { number, seats, area })
    return data
}

export async function updateTable(id, { number, seats, area }) {
    const { data } = await api.put(`/api/manager/tables/${id}`, { number, seats, area })
    return data
}

export async function deleteTable(id) {
    await api.delete(`/api/manager/tables/${id}`)
}

export async function forceReleaseTable(id) {
    const { data } = await api.post(`/api/manager/tables/${id}/release`)
    return data
}

// Floor plan for waiters and managers (backend: FloorPlanController, /api/waiter/tables)

export async function getFloorPlan() {
    const { data } = await api.get('/api/waiter/tables')
    return data
}

export async function claimTable(id) {
    const { data } = await api.post(`/api/waiter/tables/${id}/claim`)
    return data
}

export async function releaseTable(id) {
    const { data } = await api.post(`/api/waiter/tables/${id}/release`)
    return data
}
