import { Badge, Button, Nav, Navbar } from 'react-bootstrap'
import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { ROLE_BADGES } from '../constants/roles'

// Shared top bar. Links are shown per role; the routes themselves are still guarded by ProtectedRoute.
export default function AppNavbar() {
    const { profile, logout } = useAuth()
    const isManager = profile.role === 'MANAGER'

    return (
        <Navbar bg="dark" variant="dark" expand="md" className="px-3">
            <Navbar.Brand as={Link} to="/">
                <img src="/lobster-svgrepo-com.svg" alt="" className="brand-logo-sm" />
                Bega Bistro
            </Navbar.Brand>
            <Navbar.Toggle aria-controls="main-nav" />
            <Navbar.Collapse id="main-nav">
                <Nav className="me-auto">
                    <Nav.Link as={NavLink} to="/" end>
                        Home
                    </Nav.Link>
                    {isManager && (
                        <>
                            <Nav.Link as={NavLink} to="/manager/menu">
                                Menu
                            </Nav.Link>
                            <Nav.Link as={NavLink} to="/manager/staff">
                                Staff
                            </Nav.Link>
                        </>
                    )}
                </Nav>
                <div className="d-flex align-items-center gap-3">
                    <span className="text-light small">{profile.name ?? profile.email}</span>
                    <Badge {...(ROLE_BADGES[profile.role] ?? ROLE_BADGES.CLIENT)}>{profile.role}</Badge>
                    <Button size="sm" variant="outline-light" onClick={logout}>
                        Log out
                    </Button>
                </div>
            </Navbar.Collapse>
        </Navbar>
    )
}