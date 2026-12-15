import axios from 'axios'
import { auth } from '../firebase'

export const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'

const api = axios.create({ baseURL: API_URL })

// Attach the Firebase ID token to every request. getIdToken() returns the
// cached token and refreshes it automatically when it is about to expire.
api.interceptors.request.use(async (config) => {
    const user = auth.currentUser
    if (user) {
        const token = await user.getIdToken()
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
})

// Turns an axios error into a message we can show in the UI.
// The backend sends { time, errorMessage } for its own errors.
export function apiErrorMessage(err) {
    if (!err.response) {
        return `Can't reach the server at ${API_URL}. Is the backend running?`
    }
    const data = err.response.data
    if (data?.errorMessage) return data.errorMessage
    if (data?.detail) return data.detail
    const validationMessage = data && typeof data === 'object'
        ? Object.values(data).find((value) => typeof value === 'string')
        : null
    if (validationMessage) return validationMessage
    if (err.response.status === 401) return 'Your session is invalid or expired. Please sign in again.'
    if (err.response.status === 403) return 'You do not have access to this account.'
    return `Request failed (${err.response.status}).`
}

export default api