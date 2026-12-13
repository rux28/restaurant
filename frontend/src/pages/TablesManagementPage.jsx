import { useEffect, useState } from 'react'
import { Alert, Badge, Button, Card, Col, Container, Form, Modal, Row, Spinner, Table } from 'react-bootstrap'
import { apiErrorMessage } from '../api/client'
import { createTable, deleteTable, forceReleaseTable, getTables, updateTable } from '../api/tables'
import AppNavbar from '../components/AppNavbar'
import { AREA_LABELS, groupTablesByArea, TABLE_AREAS, TABLE_STATUS_BADGES } from '../constants/tables'

const EMPTY_FORM = { number: '', seats: '', area: 'INDOOR' }

/*
 * Table management (manager): add, edit and delete the restaurant's tables, and release
 * a table a waiter forgot to release. Deleting archives the table on the backend.
 */
export default function TablesManagementPage() {
    const [tables, setTables] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [notice, setNotice] = useState(null)
    const [busyId, setBusyId] = useState(null)

    const [form, setForm] = useState(EMPTY_FORM)
    const [editingId, setEditingId] = useState(null)
    const [formErrors, setFormErrors] = useState({})
    const [saving, setSaving] = useState(false)

    const [toDelete, setToDelete] = useState(null)

    useEffect(() => {
        let ignore = false
        getTables()
            .then((data) => !ignore && setTables(data))
            .catch((err) => !ignore && setError(apiErrorMessage(err)))
            .finally(() => !ignore && setLoading(false))
        return () => {
            ignore = true
        }
    }, [])

    const clearMessages = () => {
        setError(null)
        setNotice(null)
    }

    const replaceRow = (updated) => setTables((rows) => rows.map((row) => (row.id === updated.id ? updated : row)))

    const resetForm = () => {
        setForm(EMPTY_FORM)
        setEditingId(null)
        setFormErrors({})
    }

    const startEdit = (table) => {
        clearMessages()
        setFormErrors({})
        setEditingId(table.id)
        setForm({ number: String(table.number), seats: String(table.seats), area: table.area })
        window.scrollTo({ top: 0, behavior: 'smooth' })
    }

    const handleSubmit = async (event) => {
        event.preventDefault()
        setSaving(true)
        setFormErrors({})
        clearMessages()
        const payload = {
            number: form.number === '' ? null : Number(form.number),
            seats: form.seats === '' ? null : Number(form.seats),
            area: form.area,
        }
        try {
            if (editingId) {
                const updated = await updateTable(editingId, payload)
                replaceRow(updated)
                setNotice(`Table ${updated.number} was updated.`)
            } else {
                const created = await createTable(payload)
                setTables((rows) => [...rows, created])
                setNotice(`Table ${created.number} was added.`)
            }
            resetForm()
        } catch (err) {
            const data = err.response?.data
            // Bean Validation errors come back as { field: message }
            if (err.response?.status === 400 && data && !data.errorMessage) {
                setFormErrors(data)
            } else {
                setError(apiErrorMessage(err))
            }
        } finally {
            setSaving(false)
        }
    }

    const handleRelease = async (table) => {
        setBusyId(table.id)
        clearMessages()
        try {
            const updated = await forceReleaseTable(table.id)
            replaceRow(updated)
            setNotice(`Table ${updated.number} is free again.`)
        } catch (err) {
            setError(apiErrorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    const handleDelete = async () => {
        const table = toDelete
        setToDelete(null)
        setBusyId(table.id)
        clearMessages()
        try {
            await deleteTable(table.id)
            setTables((rows) => rows.filter((row) => row.id !== table.id))
            if (editingId === table.id) resetForm()
            setNotice(`Table ${table.number} was removed.`)
        } catch (err) {
            setError(apiErrorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    const totalSeats = tables.reduce((sum, t) => sum + t.seats, 0)

    return (
        <>
            <AppNavbar />

            <Container className="py-4">
                <h1 className="h3 mb-1">Tables</h1>
                <p className="text-muted mb-4">Set up the restaurant's tables. Waiters claim them on the floor plan.</p>

                {error && (
                    <Alert variant="danger" dismissible onClose={() => setError(null)}>
                        {error}
                    </Alert>
                )}
                {notice && (
                    <Alert variant="success" dismissible onClose={() => setNotice(null)}>
                        {notice}
                    </Alert>
                )}

                <Card className="mb-4">
                    <Card.Body>
                        <Card.Title className="h5">{editingId ? `Edit table ${form.number}` : 'Add table'}</Card.Title>
                        <Form onSubmit={handleSubmit} noValidate>
                            <Row className="g-3 align-items-start">
                                <Col sm={4} md={3}>
                                    <Form.Group controlId="table-number">
                                        <Form.Label>Table number</Form.Label>
                                        <Form.Control
                                            type="number"
                                            min="1"
                                            max="999"
                                            value={form.number}
                                            onChange={(e) => setForm({ ...form, number: e.target.value })}
                                            isInvalid={Boolean(formErrors.number)}
                                            required
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.number}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col sm={4} md={3}>
                                    <Form.Group controlId="table-seats">
                                        <Form.Label>Seats</Form.Label>
                                        <Form.Control
                                            type="number"
                                            min="1"
                                            max="30"
                                            value={form.seats}
                                            onChange={(e) => setForm({ ...form, seats: e.target.value })}
                                            isInvalid={Boolean(formErrors.seats)}
                                            required
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.seats}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col sm={4} md={3}>
                                    <Form.Group controlId="table-area">
                                        <Form.Label>Area</Form.Label>
                                        <Form.Select
                                            value={form.area}
                                            onChange={(e) => setForm({ ...form, area: e.target.value })}
                                            isInvalid={Boolean(formErrors.area)}
                                        >
                                            {TABLE_AREAS.map((area) => (
                                                <option key={area} value={area}>
                                                    {AREA_LABELS[area]}
                                                </option>
                                            ))}
                                        </Form.Select>
                                        <Form.Control.Feedback type="invalid">{formErrors.area}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={3}>
                                    <Form.Label className="d-none d-md-block">&nbsp;</Form.Label>
                                    <div className="d-flex gap-2">
                                        {editingId && (
                                            <Button variant="outline-secondary" onClick={resetForm} disabled={saving}>
                                                Cancel
                                            </Button>
                                        )}
                                        <Button
                                            type="submit"
                                            className="flex-grow-1"
                                            disabled={saving || form.number === '' || form.seats === ''}
                                        >
                                            {saving && <Spinner size="sm" animation="border" className="me-2" />}
                                            {editingId ? 'Save' : 'Add table'}
                                        </Button>
                                    </div>
                                </Col>
                            </Row>
                        </Form>
                    </Card.Body>
                </Card>

                <Card>
                    <Card.Body>
                        <Card.Title className="h5 mb-3">
                            All tables{' '}
                            {!loading && (
                                <span className="text-muted">
                                    ({tables.length} tables, {totalSeats} seats)
                                </span>
                            )}
                        </Card.Title>

                        {loading ? (
                            <div className="d-flex justify-content-center py-4">
                                <Spinner animation="border" role="status" />
                            </div>
                        ) : tables.length === 0 ? (
                            <p className="text-muted mb-0">No tables yet. Add the first one above.</p>
                        ) : (
                            groupTablesByArea(tables).map(([area, areaTables]) => (
                                <section key={area} className="mb-4">
                                    <h2 className="h6 text-uppercase text-muted mb-2">
                                        {AREA_LABELS[area]} ({areaTables.length})
                                    </h2>
                                    <Table responsive hover className="align-middle mb-0">
                                        <thead>
                                        <tr>
                                            <th style={{ width: 110 }}>Table</th>
                                            <th style={{ width: 90 }}>Seats</th>
                                            <th>Status</th>
                                            <th className="text-end">Actions</th>
                                        </tr>
                                        </thead>
                                        <tbody>
                                        {areaTables.map((table) => {
                                            const busy = busyId === table.id
                                            const badge = TABLE_STATUS_BADGES[table.status] ?? TABLE_STATUS_BADGES.FREE
                                            return (
                                                <tr
                                                    key={table.id}
                                                    style={editingId === table.id ? { outline: '2px solid var(--bs-primary)' } : undefined}
                                                >
                                                    <td className="fw-semibold">{table.number}</td>
                                                    <td>{table.seats}</td>
                                                    <td>
                                                        <Badge bg={badge.bg}>{badge.label}</Badge>
                                                        {table.claimedByName && (
                                                            <span className="small text-muted ms-2">by {table.claimedByName}</span>
                                                        )}
                                                        {table.reservationTime && (
                                                            <span className="small text-muted ms-2">
                                                                booked {table.reservationTime} for {table.reservationPartySize}
                                                            </span>
                                                        )}
                                                    </td>
                                                    <td className="text-end text-nowrap">
                                                        {table.claimedById && (
                                                            <Button
                                                                size="sm"
                                                                variant="outline-dark"
                                                                className="me-2"
                                                                onClick={() => handleRelease(table)}
                                                                disabled={busy}
                                                                title="Free the table, e.g. if the waiter forgot to release it"
                                                            >
                                                                Release
                                                            </Button>
                                                        )}
                                                        <Button
                                                            size="sm"
                                                            variant="outline-dark"
                                                            className="me-2"
                                                            onClick={() => startEdit(table)}
                                                            disabled={busy}
                                                        >
                                                            Edit
                                                        </Button>
                                                        <Button
                                                            size="sm"
                                                            variant="outline-danger"
                                                            onClick={() => setToDelete(table)}
                                                            disabled={busy || Boolean(table.claimedById)}
                                                            title={table.claimedById ? 'Release the table before deleting it' : undefined}
                                                        >
                                                            {busy && <Spinner size="sm" animation="border" className="me-1" />}
                                                            Delete
                                                        </Button>
                                                    </td>
                                                </tr>
                                            )
                                        })}
                                        </tbody>
                                    </Table>
                                </section>
                            ))
                        )}
                    </Card.Body>
                </Card>
            </Container>

            <Modal show={Boolean(toDelete)} onHide={() => setToDelete(null)} centered>
                <Modal.Header closeButton>
                    <Modal.Title className="h5">Delete table</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    Remove <strong>table {toDelete?.number}</strong>? It will disappear from the floor plan.
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="outline-secondary" onClick={() => setToDelete(null)}>
                        Cancel
                    </Button>
                    <Button variant="danger" onClick={handleDelete}>
                        Delete
                    </Button>
                </Modal.Footer>
            </Modal>
        </>
    )
}
