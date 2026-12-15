import { useCallback, useEffect, useMemo, useState } from 'react'
import { Alert, Badge, Button, ButtonGroup, Card, Col, Container, Row, Spinner } from 'react-bootstrap'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { apiErrorMessage } from '../api/client'
import { claimTable, getFloorPlan, releaseTable } from '../api/tables'
import AppNavbar from '../components/AppNavbar'
import { AREA_LABELS, groupTablesByArea, TABLE_STATUS_BADGES } from '../constants/tables'
import { getLatestTableSettlement } from '../utils/payment'

// No real-time updates yet (WebSocket comes later), so poll so claims by other waiters show up
const REFRESH_MS = 15000

const FILTERS = [
    ['ALL', 'All tables'],
    ['FREE', 'Free'],
    ['MINE', 'My tables'],
]

/*
 * UC-4 Claim tables on the floor plan (waiters and managers).
 * Shows every table with its status; a waiter claims free tables for their shift and releases them after.
 */
export default function FloorPlanPage() {
    const { profile } = useAuth()

    const [tables, setTables] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [busyId, setBusyId] = useState(null)
    const [filter, setFilter] = useState('ALL')

    const load = useCallback(
        () =>
            getFloorPlan()
                .then((data) => {
                    setTables(data)
                    setError(null)
                })
                .catch((err) => setError(apiErrorMessage(err)))
                .finally(() => setLoading(false)),
        [],
    )

    useEffect(() => {
        let ignore = false
        const refresh = () =>
            getFloorPlan()
                .then((data) => !ignore && (setTables(data), setError(null)))
                .catch((err) => !ignore && setError(apiErrorMessage(err)))
                .finally(() => !ignore && setLoading(false))
        refresh()
        const timer = setInterval(refresh, REFRESH_MS)
        return () => {
            ignore = true
            clearInterval(timer)
        }
    }, [])

    const runAction = async (table, action) => {
        setBusyId(table.id)
        setError(null)
        try {
            const updated = await action(table.id)
            setTables((rows) => rows.map((row) => (row.id === updated.id ? updated : row)))
        } catch (err) {
            setError(apiErrorMessage(err))
            // Someone else probably claimed it first: show the current state
            if (err.response?.status === 409) load()
        } finally {
            setBusyId(null)
        }
    }

    const isMine = (table) => table.claimedById === profile.id
    const myNumbers = tables
        .filter(isMine)
        .map((t) => t.number)
        .sort((a, b) => a - b)

    const visibleTables = useMemo(
        () =>
            tables.filter((t) => {
                if (filter === 'FREE') return t.status === 'FREE'
                if (filter === 'MINE') return t.claimedById === profile.id
                return true
            }),
        [tables, filter, profile.id],
    )

    return (
        <>
            <AppNavbar />

            <Container className="py-4">
                <div className="d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
                    <div>
                        <h1 className="h3 mb-1">Floor plan</h1>
                        <p className="text-muted mb-0">
                            {myNumbers.length === 0
                                ? 'Claim the tables you serve this shift.'
                                : `Your tables: ${myNumbers.join(', ')}.`}
                        </p>
                    </div>
                    <div className="d-flex flex-wrap gap-2">
                        <ButtonGroup aria-label="Filter tables">
                            {FILTERS.map(([value, label]) => (
                                <Button
                                    key={value}
                                    variant={filter === value ? 'primary' : 'outline-dark'}
                                    onClick={() => setFilter(value)}
                                    aria-pressed={filter === value}
                                >
                                    {label}
                                </Button>
                            ))}
                        </ButtonGroup>
                        <Button variant="outline-dark" onClick={load}>
                            Refresh
                        </Button>
                    </div>
                </div>

                {error && (
                    <Alert variant="danger" dismissible onClose={() => setError(null)}>
                        {error}
                    </Alert>
                )}

                {loading ? (
                    <div className="d-flex justify-content-center py-5">
                        <Spinner animation="border" role="status" />
                    </div>
                ) : tables.length === 0 ? (
                    <p className="text-muted">No tables have been set up yet. A manager can add them on the Tables page.</p>
                ) : visibleTables.length === 0 ? (
                    <p className="text-muted">
                        {filter === 'MINE' ? "You haven't claimed any tables yet." : 'No free tables right now.'}
                    </p>
                ) : (
                    groupTablesByArea(visibleTables).map(([area, areaTables]) => (
                        <section key={area} className="mb-4">
                            <h2 className="h5 mb-3">{AREA_LABELS[area]}</h2>
                            <Row xs={2} sm={3} md={4} lg={6} className="g-3">
                                {areaTables.map((table) => (
                                    <Col key={table.id}>
                                        <TableTile
                                            table={table}
                                            mine={isMine(table)}
                                            busy={busyId === table.id}
                                            onClaim={() => runAction(table, claimTable)}
                                            onRelease={() => runAction(table, releaseTable)}
                                            canViewOrders={profile.role === 'MANAGER'}
                                        />
                                    </Col>
                                ))}
                            </Row>
                        </section>
                    ))
                )}
            </Container>
        </>
    )
}

function TableTile({ table, mine, busy, canViewOrders, onClaim, onRelease }) {
    const badge = mine
        ? { bg: 'primary', text: 'dark', label: 'Yours' }
        : TABLE_STATUS_BADGES[table.status] ?? TABLE_STATUS_BADGES.FREE
    const occupied = table.status === 'OCCUPIED'
    const localSettlement = getLatestTableSettlement(table.id)

    return (
        <Card className="h-100 text-center" border={mine ? 'primary' : undefined} style={mine ? { borderWidth: 2 } : undefined}>
            <Card.Body className="d-flex flex-column gap-2 p-3">
                <div className="small text-muted">Table</div>
                <div className="display-6 fw-semibold lh-1">{table.number}</div>
                <div className="small text-muted">{table.seats} seats</div>
                <div>
                    <Badge bg={badge.bg} text={badge.text}>
                        {badge.label}
                    </Badge>
                    {mine && occupied && (
                        <Badge bg="danger" className="ms-1">
                            Occupied
                        </Badge>
                    )}
                    {localSettlement && (
                        <Badge bg="success" className="ms-1">
                            Local payment record
                        </Badge>
                    )}
                </div>
                {localSettlement && (
                    <div className="small text-muted">
                        Backend table status remains {table.status.toLowerCase()}; payment was not synchronized.
                    </div>
                )}
                {!mine && table.claimedByName && (
                    <div className="small text-muted text-truncate" title={table.claimedByName}>
                        {table.claimedByName}
                    </div>
                )}
                {table.reservationTime && (
                    <div
                        className="small text-truncate"
                        title={`Booked by ${table.reservationGuestName} for ${table.reservationPartySize}`}
                    >
                        Booked {table.reservationTime} · {table.reservationPartySize} ppl
                    </div>
                )}
                <div className="mt-auto d-grid gap-1">
                    {mine && (
                        <Button as={Link} to={`/waiter/tables/${table.id}`} size="sm" variant="primary">
                            {occupied ? 'Order' : 'Take order'}
                        </Button>
                    )}
                    {mine && (
                        <Button
                            size="sm"
                            variant="outline-dark"
                            onClick={onRelease}
                            disabled={busy || occupied}
                            title={occupied ? 'Settle the bill before releasing the table' : undefined}
                        >
                            {busy && <Spinner size="sm" animation="border" className="me-1" />}
                            Release
                        </Button>
                    )}
                    {/* An occupied table nobody serves (a manager released it) can be taken over */}
                    {!mine && !table.claimedById && (
                        <Button size="sm" variant="primary" onClick={onClaim} disabled={busy}>
                            {busy && <Spinner size="sm" animation="border" className="me-1" />}
                            Claim
                        </Button>
                    )}
                    {!mine && canViewOrders && occupied && (
                        <Button as={Link} to={`/waiter/tables/${table.id}`} size="sm" variant="outline-dark">
                            View order
                        </Button>
                    )}
                </div>
            </Card.Body>
        </Card>
    )
}
