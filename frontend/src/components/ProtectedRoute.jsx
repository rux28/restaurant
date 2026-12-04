import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { Container, Spinner } from 'react-bootstrap'
import { useAuth } from '../auth/useAuth'

// Usage: <Route element={<ProtectedRoute roles={['MANAGER']} />}> ...child routes... </Route>
// Without `roles`, any signed-in user can enter.
export default function ProtectedRoute({ roles }) {
    const { profile, loading } = useAuth()
    const location = useLocation()

    if (loading) {
        return (
            <Container className="d-flex justify-content-center py-5">
                <Spinner animation="border" role="status" />
            </Container>
        )
    }

    if (!profile) {
        return <Navigate to="/login" replace state={{ from: location }} />
    }

    if (roles && !roles.includes(profile.role)) {
        return <Navigate to="/" replace />
    }

    return <Outlet />
}