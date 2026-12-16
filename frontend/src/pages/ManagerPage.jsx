import { Link } from 'react-router-dom'
import { Button, Card, Col, Container, Row } from 'react-bootstrap'
import AppNavbar from '../components/AppNavbar'

export default function ManagerPage() {
    return (
        <>
            <AppNavbar />
            <Container className="py-4">
                <h1 className="h3 mb-1">Manager dashboard</h1>
                <p className="text-muted mb-4">Manager tools and reports for restaurant operations.</p>

                <Row className="g-3">
                    <Col md={6} lg={4}>
                        <Card className="h-100">
                            <Card.Body className="d-flex flex-column">
                                <Card.Title>Earnings &amp; tips</Card.Title>
                                <Card.Text className="text-muted">
                                    Review sales, tips and payment breakdowns for a selected date range.
                                </Card.Text>
                                <Button as={Link} to="/manager/reports/earnings-tips" className="mt-auto">
                                    Open report
                                </Button>
                            </Card.Body>
                        </Card>
                    </Col>
                    <Col md={6} lg={4}>
                        <Card className="h-100">
                            <Card.Body className="d-flex flex-column">
                                <Card.Title>Staff</Card.Title>
                                <Card.Text className="text-muted">Manage restaurant staff accounts and details.</Card.Text>
                                <Button as={Link} to="/manager/staff" variant="outline-primary" className="mt-auto">
                                    Manage staff
                                </Button>
                            </Card.Body>
                        </Card>
                    </Col>
                    <Col md={6} lg={4}>
                        <Card className="h-100">
                            <Card.Body className="d-flex flex-column">
                                <Card.Title>Restaurant setup</Card.Title>
                                <Card.Text className="text-muted">Manage the menu and dining room tables.</Card.Text>
                                <div className="d-flex gap-2 mt-auto">
                                    <Button as={Link} to="/manager/menu" variant="outline-primary">
                                        Menu
                                    </Button>
                                    <Button as={Link} to="/manager/tables" variant="outline-primary">
                                        Tables
                                    </Button>
                                </div>
                            </Card.Body>
                        </Card>
                    </Col>
                </Row>
            </Container>
        </>
    )
}