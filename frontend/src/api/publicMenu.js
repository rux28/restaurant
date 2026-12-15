import api from './client'

// No login needed (backend: PublicMenuController, /api/public/menu). Only available items are returned.
export async function getPublicMenu() {
    const { data } = await api.get('/api/public/menu')
    return data
}
