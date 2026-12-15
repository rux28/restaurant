import { Badge, Button, Nav, Navbar } from 'react-bootstrap'
import { Link, NavLink, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { ROLE_BADGES } from '../constants/roles'
import { getNavigationLinks } from '../constants/navigation'

// Shared top bar. Links are shown per role; the routes themselves are still guarded by ProtectedRoute.
// Also used on public pages (the menu), where nobody may be signed in.
export default function AppNavbar() {
    const { profile, logout } = useAuth()
    const location = useLocation()
    const navigationLinks = getNavigationLinks(profile)

    return (
        <Navbar bg="dark" variant="dark" expand="md" className="px-3">
            <Navbar.Brand as={Link} to={profile ? '/' : '/menu'}>
                <img src="/lobster-svgrepo-com.svg" alt="" className="brand-logo-sm" />
                Bega Bistro
            </Navbar.Brand>
            <Navbar.Toggle aria-controls="main-nav" />
            <Navbar.Collapse id="main-nav">
                <Nav className="me-auto">
                    {navigationLinks.map(({ label, to }) => (
                        <Nav.Link as={NavLink} to={to} end={to === '/'} key={to}>
                            {label}
                        </Nav.Link>
                    ))}
                </Nav>
                {profile ? (
                    <div className="navbar-account d-flex flex-column flex-md-row align-items-start align-items-md-center gap-2 gap-md-3 py-2 py-md-0">
                        <span className="text-light small text-truncate navbar-account-name" title={profile.name ?? profile.email}>
                            {profile.name ?? profile.email}
                        </span>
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
