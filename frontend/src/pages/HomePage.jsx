import { useState } from 'react'
import { Button, Card, Col, Container, Row } from 'react-bootstrap'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import AppNavbar from '../components/AppNavbar'
import { getNavigationLinks } from '../constants/navigation'

const HOME_MEDIA = [
    { type: 'placeholder', title: 'A seat at the table', caption: 'Dining room photo placeholder', style: 'dining' },
    { type: 'placeholder', title: 'Made in our kitchen', caption: 'Food photo placeholder', style: 'food' },
    { type: 'placeholder', title: 'Slow evenings outside', caption: 'Terrace photo placeholder', style: 'terrace' },
]

export default function HomePage() {
    const { profile } = useAuth()
    const shortcuts = getNavigationLinks(profile).filter(({ to }) => to !== '/')
    const [activeSlide, setActiveSlide] = useState(0)
    const activeMedia = HOME_MEDIA[activeSlide]

    const showPreviousSlide = () => {
        setActiveSlide((current) => (current - 1 + HOME_MEDIA.length) % HOME_MEDIA.length)
    }

    const showNextSlide = () => {
        setActiveSlide((current) => (current + 1) % HOME_MEDIA.length)
    }

    return (
        <>
            <AppNavbar />
            <main className="home-page">
                <Container className="py-4 py-md-5">
                    <section className="home-hero rounded-4 py-4 py-md-5 mb-4">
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
                        <div className="home-carousel" role="region" aria-label="Restaurant photos and videos" aria-roledescription="carousel">
                            <Card className="overflow-hidden">
                                <div className="home-carousel-frame">
                                    {activeMedia.type === 'image' && (
                                        <img src={activeMedia.src} alt={activeMedia.alt} />
                                    )}
                                    {activeMedia.type === 'video' && activeMedia.embedUrl && (
                                        <iframe
                                            src={activeMedia.embedUrl}
                                            title={activeMedia.title}
                                            allow="encrypted-media; picture-in-picture; fullscreen"
                                            allowFullScreen
                                            referrerPolicy="strict-origin-when-cross-origin"
                                            sandbox="allow-scripts allow-same-origin allow-presentation"
                                        />
                                    )}
                                    {activeMedia.type === 'placeholder' && (
                                        <div
                                            className={`home-photo-placeholder home-photo-placeholder--${activeMedia.style}`}
                                            role="img"
                                            aria-label={`${activeMedia.caption}; ${activeMedia.title}`}
                                        >
                                            <span>{activeMedia.caption}</span>
                                        </div>
                                    )}
                                    {activeMedia.type === 'video' && !activeMedia.embedUrl && (
                                        <div className="home-carousel-video-prompt">Add an embedded video URL to this slide.</div>
                                    )}
                                    <button
                                        type="button"
                                        className="home-carousel-edge-button home-carousel-edge-button--previous"
                                        onClick={showPreviousSlide}
                                        aria-label="Show previous slide"
                                    >
                                        <span aria-hidden="true">‹</span>
                                    </button>
                                    <button
                                        type="button"
                                        className="home-carousel-edge-button home-carousel-edge-button--next"
                                        onClick={showNextSlide}
                                        aria-label="Show next slide"
                                    >
                                        <span aria-hidden="true">›</span>
                                    </button>
                                </div>
                                <Card.Body>
                                    <Card.Title className="h5 mb-1">{activeMedia.title}</Card.Title>
                                    <Card.Text className="small text-muted mb-0">
                                        {activeMedia.type === 'video' ? 'Embedded restaurant video' : 'Replace this placeholder with a restaurant photo.'}
                                    </Card.Text>
                                </Card.Body>
                            </Card>
                            <div className="home-carousel-controls">
                                <Button variant="outline-dark" size="lg" onClick={showPreviousSlide} aria-label="Show previous slide">
                                    Previous
                                </Button>
                                <div className="home-carousel-indicators" aria-label="Choose a slide">
                                    {HOME_MEDIA.map((media, index) => (
                                        <button
                                            key={media.title}
                                            type="button"
                                            className={`home-carousel-indicator${index === activeSlide ? ' is-active' : ''}`}
                                            aria-label={`Show slide ${index + 1}: ${media.title}`}
                                            aria-current={index === activeSlide ? 'true' : undefined}
                                            onClick={() => setActiveSlide(index)}
                                        />
                                    ))}
                                </div>
                                <span className="small text-muted" aria-live="polite">{activeSlide + 1} / {HOME_MEDIA.length}</span>
                                <Button variant="outline-dark" size="lg" onClick={showNextSlide} aria-label="Show next slide">
                                    Next
                                </Button>
                            </div>
                        </div>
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
                        </Row>
                        <Card className="home-hours-card mt-3">
                            <Card.Body>
                                <h3 className="h6 text-uppercase text-muted mb-3">Opening hours</h3>
                                <div className="home-hours">
                                    <div className="home-hours-item">
                                        <p className="small text-muted mb-1">Monday–Thursday</p>
                                        <p className="mb-0 fw-semibold">11:00–21:00</p>
                                    </div>
                                    <div className="home-hours-item">
                                        <p className="small text-muted mb-1">Friday–Saturday</p>
                                        <p className="mb-0 fw-semibold">11:00–22:00</p>
                                    </div>
                                    <div className="home-hours-item">
                                        <p className="small text-muted mb-1">Sunday</p>
                                        <p className="mb-0 fw-semibold">12:00–20:00</p>
                                    </div>
                                </div>
                            </Card.Body>
                        </Card>
                    </section>

                    <p className="small text-muted text-center mt-4 mb-0">Restaurant name, address, phone, and images are sample content only.</p>
                </Container>
            </main>
        </>
    )
}