import { useEffect, useState } from 'react'
import { Alert, Badge, Button, Card, Col, Container, Form, Modal, Row, Spinner } from 'react-bootstrap'
import { apiErrorMessage } from '../api/client'
import { cancelReservation, createReservation, getAvailability, getMyReservations } from '../api/reservations'
import AppNavbar from '../components/AppNavbar'
import { addDays, formatLongDate, MAX_DAYS_AHEAD, MAX_PARTY_SIZE, todayIso } from '../constants/reservations'

/*
 * UC-2 Reserve a table. The client picks a date and party size, sees which times have a free table,
 * picks one and confirms. The backend assigns the table and emails a confirmation.
 */
export default function ReservationsPage() {
    const today = todayIso()

    const [date, setDate] = useState(today)
    const [partySize, setPartySize] = useState(2)
    const [time, setTime] = useState(null)
    const [notes, setNotes] = useState('')
    const [reload, setReload] = useState(0) // bump to fetch the times again

    // Times for the current date + party size. `key` says which request they belong to,
    // so "loading" is simply "the times we have are for a different request".
    const key = `${date}|${partySize}|${reload}`
    const [availability, setAvailability] = useState({ key: null, slots: [], error: null })
    const loadingSlots = availability.key !== key

    const [booking, setBooking] = useState(false)
    const [error, setError] = useState(null)
    const [booked, setBooked] = useState(null) // the reservation just made

    const [mine, setMine] = useState([])
    const [loadingMine, setLoadingMine] = useState(true)
    const [toCancel, setToCancel] = useState(null)
    const [cancellingId, setCancellingId] = useState(null)

    useEffect(() => {
        let ignore = false
        getAvailability(date, partySize)
            .then((data) => !ignore && setAvailability({ key, slots: data.slots, error: null }))
            .catch((err) => !ignore && setAvailability({ key, slots: [], error: apiErrorMessage(err) }))
        return () => {
            ignore = true
        }
    }, [date, partySize, key])

    useEffect(() => {
        let ignore = false
        getMyReservations()
            .then((data) => !ignore && setMine(data))
            .catch((err) => !ignore && setError(apiErrorMessage(err)))
            .finally(() => !ignore && setLoadingMine(false))
        return () => {
            ignore = true
        }
    }, [])

    const changeDate = (value) => {
        setDate(value)
        setTime(null)
    }

    const changePartySize = (value) => {
        setPartySize(value)
        setTime(null)
    }

    const handleBook = async (event) => {
        event.preventDefault()
        setBooking(true)
        setError(null)
        setBooked(null)
        try {
            const created = await createReservation({ date, time, partySize, notes: notes.trim() || null })
            setBooked(created)
            setMine((rows) => [created, ...rows])
            setTime(null)
            setNotes('')
        } catch (err) {
            setError(apiErrorMessage(err))
            // Someone may have taken that time meanwhile: show the current times
            if (err.response?.status === 409) setTime(null)
        } finally {
            setBooking(false)
            setReload((n) => n + 1)
        }
    }

    const handleCancel = async () => {
        const reservation = toCancel
        setToCancel(null)
        setCancellingId(reservation.id)
        setError(null)
        try {
            const updated = await cancelReservation(reservation.id)
            setMine((rows) => rows.map((row) => (row.id === updated.id ? updated : row)))
            if (booked?.id === updated.id) setBooked(null)
            setReload((n) => n + 1)
        } catch (err) {
            setError(apiErrorMessage(err))
        } finally {
            setCancellingId(null)
        }
    }

    const upcoming = mine.filter((r) => r.upcoming).sort((a, b) => `${a.date}${a.time}`.localeCompare(`${b.date}${b.time}`))
    const history = mine.filter((r) => !r.upcoming)
    const freeCount = availability.slots.filter((s) => s.available).length

    return (
        <>
            <AppNavbar />

            <Container className="py-4">
                <h1 className="h3 mb-1">Reserve a table</h1>
                <p className="text-muted mb-4">Choose a day and how many people are coming, then pick a time.</p>

                {booked && (
                    <Alert variant="success" dismissible onClose={() => setBooked(null)}>
                        <strong>You're booked!</strong> {formatLongDate(booked.date)} at {booked.time} for{' '}
                        {booked.partySize} {booked.partySize === 1 ? 'person' : 'people'}, table {booked.tableNumber}. We sent a
                        confirmation to {booked.guestEmail}.
                    </Alert>
                )}
                {error && (
                    <Alert variant="danger" dismissible onClose={() => setError(null)}>
                        {error}
                    </Alert>
                )}

                <Card className="mb-4">
                    <Card.Body>
                        <Form onSubmit={handleBook}>
                            <Row className="g-3 mb-3">
                                <Col sm={6} md={4}>
                                    <Form.Group controlId="reservation-date">
                                        <Form.Label>Date</Form.Label>
                                        <Form.Control
                                            type="date"
                                            value={date}
                                            min={today}
                                            max={addDays(today, MAX_DAYS_AHEAD)}
                                            onChange={(e) => e.target.value && changeDate(e.target.value)}
                                            required
                                        />
                                    </Form.Group>
                                </Col>
                                <Col sm={6} md={3}>
                                    <Form.Group controlId="reservation-party">
                                        <Form.Label>People</Form.Label>
                                        <Form.Select value={partySize} onChange={(e) => changePartySize(Number(e.target.value))}>
                                            {Array.from({ length: MAX_PARTY_SIZE }, (_, i) => i + 1).map((n) => (
                                                <option key={n} value={n}>
                                                    {n} {n === 1 ? 'person' : 'people'}
                                                </option>
                                            ))}
                                        </Form.Select>
                                    </Form.Group>
                                </Col>
                            </Row>

                            <Form.Label className="d-block">
                                Time{' '}
                                {!loadingSlots && !availability.error && availability.slots.length > 0 && (
                                    <span className="text-muted small">({freeCount} free)</span>
                                )}
                            </Form.Label>
                            {loadingSlots ? (
                                <div className="py-3">
                                    <Spinner size="sm" animation="border" className="me-2" />
                                    Checking free tables…
                                </div>
                            ) : availability.error ? (
                                <Alert variant="warning" className="mb-3">
                                    {availability.error}
                                </Alert>
                            ) : availability.slots.length === 0 ? (
                                <p className="text-muted">There are no more times today. Please choose another day.</p>
                            ) : freeCount === 0 ? (
                                <p className="text-muted">
                                    Sorry, we're fully booked for {partySize} on this day. Please choose another day.
                                </p>
                            ) : null}
                            {!loadingSlots && availability.slots.length > 0 && (
                                <div className="d-flex flex-wrap gap-2 mb-3" role="group" aria-label="Available times">
                                    {availability.slots.map((slot) => (
                                        <Button
                                            key={slot.time}
                                            variant={time === slot.time ? 'primary' : 'outline-dark'}
                                            disabled={!slot.available}
                                            onClick={() => setTime(slot.time)}
                                            aria-pressed={time === slot.time}
                                            aria-label={slot.available ? slot.time : `${slot.time}, no free table`}
                                            style={slot.available ? { minWidth: 76 } : { minWidth: 76, textDecoration: 'line-through' }}
                                        >
                                            {slot.time}
                                        </Button>
                                    ))}
                                </div>
                            )}

                            <Form.Group controlId="reservation-notes" className="mb-3">
                                <Form.Label>Notes (optional)</Form.Label>
                                <Form.Control
                                    as="textarea"
                                    rows={2}
                                    maxLength={300}
                                    value={notes}
                                    onChange={(e) => setNotes(e.target.value)}
                                    placeholder="Birthday, high chair, allergies…"
                                />
                            </Form.Group>

                            <div className="d-flex flex-wrap align-items-center gap-3">
                                <Button type="submit" disabled={!time || booking}>
                                    {booking && <Spinner size="sm" animation="border" className="me-2" />}
                                    Confirm reservation
                                </Button>
                                {time && (
                                    <span className="text-muted small">
                                        {formatLongDate(date)} at {time}, {partySize} {partySize === 1 ? 'person' : 'people'}
                                    </span>
                                )}
                            </div>
                        </Form>
                    </Card.Body>
                </Card>

                <Card>
                    <Card.Body>
                        <Card.Title className="h5 mb-3">My reservations</Card.Title>
                        {loadingMine ? (
                            <Spinner animation="border" role="status" />
                        ) : mine.length === 0 ? (
                            <p className="text-muted mb-0">You have no reservations yet.</p>
                        ) : (
                            <>
                                {upcoming.length === 0 && <p className="text-muted">No upcoming reservations.</p>}
                                {upcoming.map((r) => (
                                    <ReservationRow
                                        key={r.id}
                                        reservation={r}
                                        action={
                                            <Button
                                                size="sm"
                                                variant="outline-danger"
                                                onClick={() => setToCancel(r)}
                                                disabled={cancellingId === r.id}
                                            >
                                                {cancellingId === r.id && <Spinner size="sm" animation="border" className="me-1" />}
                                                Cancel
                                            </Button>
                                        }
                                    />
                                ))}
                                {history.length > 0 && (
                                    <>
                                        <h2 className="h6 text-muted mt-4 mb-2">Past and cancelled</h2>
                                        {history.map((r) => (
                                            <ReservationRow key={r.id} reservation={r} muted />
                                        ))}
                                    </>
                                )}
                            </>
                        )}
                    </Card.Body>
                </Card>
            </Container>

            <Modal show={Boolean(toCancel)} onHide={() => setToCancel(null)} centered>
                <Modal.Header closeButton>
                    <Modal.Title className="h5">Cancel reservation</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    Cancel your table for {toCancel?.partySize} on{' '}
                    <strong>
                        {toCancel && formatLongDate(toCancel.date)} at {toCancel?.time}
                    </strong>
                    ?
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="outline-secondary" onClick={() => setToCancel(null)}>
                        Keep it
                    </Button>
                    <Button variant="danger" onClick={handleCancel}>
                        Cancel reservation
                    </Button>
                </Modal.Footer>
            </Modal>
        </>
    )
}

function ReservationRow({ reservation: r, action, muted }) {
    return (
        <div className={`d-flex flex-wrap align-items-center gap-2 py-2 border-bottom ${muted ? 'text-muted' : ''}`}>
            <div className="flex-grow-1">
                <div className="fw-semibold">
                    {formatLongDate(r.date)} at {r.time}
                </div>
                <div className="small">
                    {r.partySize} {r.partySize === 1 ? 'person' : 'people'} · table {r.tableNumber}
                    {r.notes && <> · {r.notes}</>}
                </div>
            </div>
            {r.status === 'CANCELLED' && <Badge bg="secondary">Cancelled</Badge>}
            {action}
        </div>
    )
}
