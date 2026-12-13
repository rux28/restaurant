import { Badge, Button, Card, Container, Navbar } from 'react-bootstrap'
import { useAuth } from '../auth/useAuth'
import AppNavbar from "../components/AppNavbar.jsx";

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
            <AppNavbar />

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