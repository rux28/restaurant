import { Button, Card, Col, Container, Row } from 'react-bootstrap'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import AppNavbar from '../components/AppNavbar'
import { getNavigationLinks } from '../constants/navigation'

const PHOTO_PLACEHOLDERS = [
    { title: 'A seat at the table', caption: 'Dining room photo placeholder', style: 'dining' },
    { title: 'Made in our kitchen', caption: 'Food photo placeholder', style: 'food' },
    { title: 'Slow evenings outside', caption: 'Terrace photo placeholder', style: 'terrace' },
]

export default function HomePage() {
    const { profile } = useAuth()
    const shortcuts = getNavigationLinks(profile).filter(({ to }) => to !== '/')

    return (
        <>
            <AppNavbar />
            <main className="home-page">
                <Container className="py-4 py-md-5">
                    <section className="home-hero rounded-4 p-4 p-md-5 mb-4">
                        <div className="home-hero-content">
                            <p className="text-uppercase small fw-semibold mb-2">Bega Bistro · Timișoara</p>
                            <h1 className="display-5 fw-semibold mb-3">Good food, good company.</h1>
                            <p className="lead mb-0">
                                A neighborhood bistro for relaxed lunches, comfortable dinners and an always cozy atmosphere.
                            </p>
                        </div>
                    </section>

                    <section className="mb-5" aria-labelledby="home-shortcuts-title">
                        <div className="d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
                            <div>
                                <h2 id="home-shortcuts-title" className="h4 mb-1">Where would you like to go?</h2>
                                <p className="text-muted mb-0">Your most useful pages, all in one place.</p>
                            </div>
                        </div>
                        <div className="home-shortcuts">
                            {shortcuts.map(({ label, to }) => (
                                <Button as={Link} to={to} key={to} variant="outline-dark" className="home-shortcut">
                                    {label}
                                    <span aria-hidden="true">→</span>
                                </Button>
                            ))}
                        </div>
                    </section>

                    <section className="mb-5" aria-labelledby="home-gallery-title">
                        <div className="mb-3">
                            <h2 id="home-gallery-title" className="h4 mb-1">A little taste of Bega</h2>
                        </div>
                        <Row xs={1} sm={2} lg={3} className="g-3">
                            {PHOTO_PLACEHOLDERS.map(({ title, caption, style }) => (
                                <Col key={style}>
                                    <Card className="h-100 overflow-hidden">
                                        <div
                                            className={`home-photo-placeholder home-photo-placeholder--${style}`}
                                            role="img"
                                            aria-label={`${caption}; ${title}`}
                                        >
                                            <span>{caption}</span>
                                        </div>
                                        <Card.Body>
                                            <Card.Title className="h5 mb-1">{title}</Card.Title>
                                            <Card.Text className="small text-muted mb-0">Replace this placeholder with a restaurant photo.</Card.Text>
                                        </Card.Body>
                                    </Card>
                                </Col>
                            ))}
                        </Row>
                    </section>

                    <section aria-labelledby="home-visit-title">
                        <div className="mb-3">
                            <h2 id="home-visit-title" className="h4 mb-1">Come by sometime</h2>
                            <p className="text-muted mb-0">The details below are fictional placeholders for this prototype.</p>
                        </div>
                        <Row xs={1} md={2} className="g-3">
                            <Col>
                                <Card className="h-100">
                                    <Card.Body>
                                        <h3 className="h6 text-uppercase text-muted">Find us</h3>
                                        <address className="mb-0">
                                            Strada Atelierului 12<br />
                                            300000 Timișoara, România
                                        </address>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col>
                                <Card className="h-100">
                                    <Card.Body>
                                        <h3 className="h6 text-uppercase text-muted">Get in touch</h3>
                                        <p className="mb-1">Phone: +40 000 000 000</p>
                                        <p className="mb-0">Email: hello@begabistro.example</p>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col>
                                <Card className="h-100">
                                    <Card.Body>
                                        <h3 className="h6 text-uppercase text-muted">Opening hours</h3>
                                        <p className="mb-1">Mon–Thu: 11:00–21:00</p>
                                        <p className="mb-1">Fri–Sat: 11:00–22:00</p>
                                        <p className="mb-0">Sun: 12:00–20:00</p>
                                    </Card.Body>
                                </Card>
                            </Col>
                        </Row>
                    </section>

                    <p className="small text-muted text-center mt-4 mb-0">Restaurant name, address, phone, and images are sample content only.</p>
                </Container>
            </main>
        </>
    )
}