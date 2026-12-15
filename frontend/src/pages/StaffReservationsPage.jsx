import { useEffect, useState } from 'react'
import { Alert, Badge, Button, Card, Container, Form, Spinner, Table } from 'react-bootstrap'
import { apiErrorMessage } from '../api/client'
import { getReservationsForDate } from '../api/reservations'
import AppNavbar from '../components/AppNavbar'
import { addDays, formatLongDate, todayIso } from '../constants/reservations'
import { AREA_LABELS } from '../constants/tables'

/*
 * The day's bookings, for waiters and managers: who is coming, when, how many, which table.
 */
export default function StaffReservationsPage() {
    const [date, setDate] = useState(todayIso())
    const [result, setResult] = useState({ date: null, reservations: [], error: null })
    const [showCancelled, setShowCancelled] = useState(false)
    const loading = result.date !== date

    useEffect(() => {
        let ignore = false
        getReservationsForDate(date)
            .then((data) => !ignore && setResult({ date, reservations: data, error: null }))
            .catch((err) => !ignore && setResult({ date, reservations: [], error: apiErrorMessage(err) }))
        return () => {
            ignore = true
        }
    }, [date])

    const confirmed = result.reservations.filter((r) => r.status === 'CONFIRMED')
    const visible = showCancelled ? result.reservations : confirmed
    const guests = confirmed.reduce((sum, r) => sum + r.partySize, 0)

    return (
        <>
            <AppNavbar />

            <Container className="py-4">
                <h1 className="h3 mb-1">Bookings</h1>
                <p className="text-muted mb-4">Table reservations made by clients.</p>

                <div className="d-flex flex-wrap align-items-center gap-2 mb-3">
                    <Button variant="outline-dark" onClick={() => setDate(addDays(date, -1))} aria-label="Previous day">
                        ‹
                    </Button>
                    <Form.Control
                        type="date"
                        value={date}
                        onChange={(e) => e.target.value && setDate(e.target.value)}
                        style={{ maxWidth: 180 }}
                        aria-label="Date"
                    />
                    <Button variant="outline-dark" onClick={() => setDate(addDays(date, 1))} aria-label="Next day">
                        ›
                    </Button>
                    {date !== todayIso() && (
                        <Button variant="link" onClick={() => setDate(todayIso())}>
                            Today
                        </Button>
                    )}
                    <Form.Check
                        type="switch"
                        id="show-cancelled"
                        label="Show cancelled"
                        className="ms-md-auto"
                        checked={showCancelled}
                        onChange={(e) => setShowCancelled(e.target.checked)}
                    />
                </div>

                {result.error && <Alert variant="danger">{result.error}</Alert>}

                <Card>
                    <Card.Body>
                        <Card.Title className="h5 mb-3">
                            {formatLongDate(date)}{' '}
                            {!loading && (
                                <span className="text-muted">
                                    ({confirmed.length} {confirmed.length === 1 ? 'booking' : 'bookings'}, {guests} guests)
                                </span>
                            )}
                        </Card.Title>

                        {loading ? (
                            <div className="d-flex justify-content-center py-4">
                                <Spinner animation="border" role="status" />
                            </div>
                        ) : visible.length === 0 ? (
                            <p className="text-muted mb-0">No bookings for this day.</p>
                        ) : (
                            <Table responsive hover className="align-middle mb-0">
                                <thead>
                                <tr>
                                    <th>Time</th>
                                    <th>Guest</th>
                                    <th>People</th>
                                    <th>Table</th>
                                    <th>Notes</th>
                                </tr>
                                </thead>
                                <tbody>
                                {visible.map((r) => (
                                    <tr key={r.id} className={r.status === 'CANCELLED' ? 'text-muted' : ''}>
                                        <td className="text-nowrap fw-semibold">
                                            {r.time}–{r.endTime}
                                        </td>
                                        <td>
                                            <div>
                                                {r.guestName}
                                                {r.status === 'CANCELLED' && (
                                                    <Badge bg="secondary" className="ms-2">
                                                        Cancelled
                                                    </Badge>
                                                )}
                                            </div>
                                            <div className="small text-muted">
                                                {r.guestPhone ?? r.guestEmail}
                                            </div>
                                        </td>
                                        <td>{r.partySize}</td>
                                        <td className="text-nowrap">
                                            {r.tableNumber}{' '}
                                            <span className="small text-muted">({AREA_LABELS[r.tableArea] ?? r.tableArea})</span>
                                        </td>
                                        <td className="small">{r.notes ?? <span className="text-muted">—</span>}</td>
                                    </tr>
                                ))}
                                </tbody>
                            </Table>
                        )}
                    </Card.Body>
                </Card>
            </Container>
        </>
    )
}
