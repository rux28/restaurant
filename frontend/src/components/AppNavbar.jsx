import { Badge, Button, Nav, Navbar } from 'react-bootstrap'
import { Link, NavLink, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { ROLE_BADGES } from '../constants/roles'

// Shared top bar. Links are shown per role; the routes themselves are still guarded by ProtectedRoute.
// Also used on public pages (the menu), where nobody may be signed in.
export default function AppNavbar() {
    const { profile, logout } = useAuth()
    const location = useLocation()
    const isManager = profile?.role === 'MANAGER'
    const isFloorStaff = isManager || profile?.role === 'WAITER'

    return (
        <Navbar bg="dark" variant="dark" expand="md" className="px-3">
            <Navbar.Brand as={Link} to={profile ? '/' : '/menu'}>
                <img src="/lobster-svgrepo-com.svg" alt="" className="brand-logo-sm" />
                Bega Bistro
            </Navbar.Brand>
            <Navbar.Toggle aria-controls="main-nav" />
            <Navbar.Collapse id="main-nav">
                <Nav className="me-auto">
                    {profile && (
                        <Nav.Link as={NavLink} to="/" end>
                            Home
                        </Nav.Link>
                    )}
                    <Nav.Link as={NavLink} to="/menu">
                        Menu
                    </Nav.Link>
                    {profile && !isFloorStaff && (
                        <Nav.Link as={NavLink} to="/reservations">
                            Reservations
                        </Nav.Link>
                    )}
                    {isFloorStaff && (
                        <>
                            <Nav.Link as={NavLink} to="/waiter/tables">
                                Floor plan
                            </Nav.Link>
                            <Nav.Link as={NavLink} to="/waiter/reservations">
                                Bookings
                            </Nav.Link>
                        </>
                    )}
                    {isManager && (
                        <>
                            <Nav.Link as={NavLink} to="/manager/menu">
                                Edit menu
                            </Nav.Link>
                            <Nav.Link as={NavLink} to="/manager/tables">
                                Tables
                            </Nav.Link>
                            <Nav.Link as={NavLink} to="/manager/staff">
                                Staff
                            </Nav.Link>
                        </>
                    )}
                </Nav>
                {profile ? (
                    <div className="d-flex align-items-center gap-3">
                        <span className="text-light small">{profile.name ?? profile.email}</span>
                        <Badge {...(ROLE_BADGES[profile.role] ?? ROLE_BADGES.CLIENT)}>{profile.role}</Badge>
                        <Button size="sm" variant="outline-light" onClick={logout}>
                            Log out
                        </Button>
                    </div>
                ) : (
                    <Button as={Link} to="/login" state={{ from: location }} size="sm" variant="outline-light">
                        Sign in
                    </Button>
                )}
            </Navbar.Collapse>
        </Navbar>
    )
}
