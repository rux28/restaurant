import { useState } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { Alert, Button, Card, Container, Form, Spinner } from 'react-bootstrap'
import { useAuth } from '../auth/useAuth'

export default function LoginPage() {
    const { profile, loading, error, loginWithGoogle, loginWithEmail, register } = useAuth()
    const location = useLocation()

    const [mode, setMode] = useState('login') // 'login' | 'register'
    const [name, setName] = useState('')
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [submitting, setSubmitting] = useState(false)

    if (profile) {
        const from = location.state?.from?.pathname ?? '/'
        return <Navigate to={from} replace />
    }

    const busy = submitting || loading

    const handleSubmit = async (event) => {
        event.preventDefault()
        setSubmitting(true)
        if (mode === 'login') {
            await loginWithEmail(email, password)
        } else {
            await register(name, email, password)
        }
        setSubmitting(false)
    }

    const handleGoogle = async () => {
        setSubmitting(true)
        await loginWithGoogle()
        setSubmitting(false)
    }

    const isLogin = mode === 'login'

    return (
        <Container className="d-flex justify-content-center align-items-center min-vh-100">
            <Card className="shadow-sm" style={{ width: '100%', maxWidth: 420 }}>
                <Card.Body className="p-4">
                    <div className="text-center mb-2">
                        <img src="/lobster-svgrepo-com.svg" alt="" className="brand-logo" />
                    </div>
                    <h1 className="h3 text-center mb-1">Bega Bistro</h1>
                    <p className="text-center text-muted mb-4">
                        {isLogin ? 'Sign in to your account' : 'Create a client account'}
                    </p>

                    {error && <Alert variant="danger">{error}</Alert>}

                    <Button
                        variant="outline-dark"
                        className="w-100 mb-3 d-flex align-items-center justify-content-center gap-2"
                        onClick={handleGoogle}
                        disabled={busy}
                    >
                        <GoogleIcon />
                        Continue with Google
                    </Button>

                    <div className="d-flex align-items-center my-3">
                        <hr className="flex-grow-1" />
                        <span className="mx-2 text-muted small">or</span>
                        <hr className="flex-grow-1" />
                    </div>

                    <Form onSubmit={handleSubmit}>
                        {!isLogin && (
                            <Form.Group className="mb-3" controlId="name">
                                <Form.Label>Name</Form.Label>
                                <Form.Control
                                    value={name}
                                    onChange={(e) => setName(e.target.value)}
                                    autoComplete="name"
                                    required
                                />
                            </Form.Group>
                        )}
                        <Form.Group className="mb-3" controlId="email">
                            <Form.Label>Email</Form.Label>
                            <Form.Control
                                type="email"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                autoComplete="email"
                                required
                            />
                        </Form.Group>
                        <Form.Group className="mb-4" controlId="password">
                            <Form.Label>Password</Form.Label>
                            <Form.Control
                                type="password"
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                autoComplete={isLogin ? 'current-password' : 'new-password'}
                                minLength={6}
                                required
                            />
                        </Form.Group>
                        <Button type="submit" className="w-100" disabled={busy}>
                            {busy && <Spinner size="sm" animation="border" className="me-2" />}
                            {isLogin ? 'Sign in' : 'Create account'}
                        </Button>
                    </Form>

                    <p className="text-center mt-4 mb-0 small">
                        {isLogin ? "Don't have an account? " : 'Already have an account? '}
                        <Button
                            variant="link"
                            className="p-0 align-baseline small"
                            onClick={() => setMode(isLogin ? 'register' : 'login')}
                        >
                            {isLogin ? 'Create one' : 'Sign in'}
                        </Button>
                    </p>
                </Card.Body>
            </Card>
        </Container>
    )
}

function GoogleIcon() {
    return (
        <svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true">
            <path fill="#FFC107" d="M43.6 20.5H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.4-.4-3.5z" />
            <path fill="#FF3D00" d="M6.3 14.7l6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z" />
            <path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z" />
            <path fill="#1976D2" d="M43.6 20.5H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.4-.4-3.5z" />
        </svg>
    )
}