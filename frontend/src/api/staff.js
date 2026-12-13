import api from './client'

// Manager-only endpoints (backend: StaffController, /api/manager/staff)

export async function getStaff() {
    const { data } = await api.get('/api/manager/staff')
    return data
}

export async function createStaff({ email, name, role }) {
    const { data } = await api.post('/api/manager/staff', { email, name, role })
    return data
}

export async function changeStaffRole(id, role) {
    const { data } = await api.patch(`/api/manager/staff/${id}/role`, { role })
    return data
}

export async function changeStaffStatus(id, status) {
    const { data } = await api.patch(`/api/manager/staff/${id}/status`, { status })
    return data
}