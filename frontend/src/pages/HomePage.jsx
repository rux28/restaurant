import { Badge, Button, Card, Container, Navbar } from 'react-bootstrap'
import { useAuth } from '../auth/useAuth'

// bg = Bootstrap color (themed in index.css), text = badge text color for contrast
const ROLE_BADGES = {
    CLIENT: { bg: 'light', text: 'dark' },
    WAITER: { bg: 'secondary', text: 'light' },
    MANAGER: { bg: 'primary', text: 'dark' },
}

export default function HomePage() {
    const { profile, logout } = useAuth()

    return (
        <>
            <Navbar bg="dark" variant="dark" className="px-3">
                <Navbar.Brand>
                    <img src="/lobster-svgrepo-com.svg" alt="" className="brand-logo-sm" />
                    Bega Bistro
                </Navbar.Brand>
                <div className="ms-auto d-flex align-items-center gap-3">
                    <span className="text-light small">{profile.name ?? profile.email}</span>
                    <Badge {...(ROLE_BADGES[profile.role] ?? ROLE_BADGES.CLIENT)}>{profile.role}</Badge>
                    <Button size="sm" variant="outline-light" onClick={logout}>
                        Log out
                    </Button>
                </div>
            </Navbar>

            <Container className="py-5">
                <Card>
                    <Card.Body>
                        <Card.Title>Welcome{profile.name ? `, ${profile.name}` : ''}!</Card.Title>
                        <Card.Text className="mb-1">Email: {profile.email}</Card.Text>
                        <Card.Text>Role: {profile.role}</Card.Text>
                    </Card.Body>
                </Card>
            </Container>
        </>
    )
}