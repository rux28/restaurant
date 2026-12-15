import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Alert, Badge, Button, ButtonGroup, Card, Col, Container, Form, Row, Spinner } from 'react-bootstrap'
import { useAuth } from '../auth/useAuth'
import { apiErrorMessage } from '../api/client'
import { addOrderItem, getOrder, removeOrderItem, sendOrderToKitchen, settleOrder, updateOrderItem } from '../api/orders'
import { getPublicMenu } from '../api/publicMenu'
import { getFloorPlan } from '../api/tables'
import AppNavbar from '../components/AppNavbar'
import PaymentModal from '../components/PaymentModal'
import { CATEGORY_LABELS, formatPrice, MENU_CATEGORIES } from '../constants/menu'
import {
    clearPendingSettlementRequest,
    getPendingSettlementRequest,
    PAYMENT_METHOD_LABELS,
    savePendingSettlementRequest,
} from '../utils/payment'

/*
 * UC-5 Enter a dine-in order. The waiter who claimed the table adds dishes from the menu,
 * changes quantities or notes, then sends the new items to the kitchen. Sent items are locked.
 * Managers can look at any table's order.
 */
export default function TableOrderPage() {
    const { tableId } = useParams()
    const { profile } = useAuth()

    const [table, setTable] = useState(null)
    const [order, setOrder] = useState(null)
    const [menu, setMenu] = useState([])
    const [loadedTableId, setLoadedTableId] = useState(null)
    const [error, setError] = useState(null)
    const [notice, setNotice] = useState(null)
    const [settlement, setSettlement] = useState(null)
    const [pendingSettlement, setPendingSettlement] = useState(() => getPendingSettlementRequest(tableId))
    const [settlementBusy, setSettlementBusy] = useState(false)
    const [settlementError, setSettlementError] = useState(null)
    const [settlementRefreshBlocked, setSettlementRefreshBlocked] = useState(false)
    const [showPayment, setShowPayment] = useState(false)
    const [busy, setBusy] = useState(null) // what is being saved: 'send', `add-<id>`, `item-<id>`

    const [category, setCategory] = useState('ALL')
    const [search, setSearch] = useState('')

    useEffect(() => {
        let ignore = false
        Promise.all([
            getFloorPlan(),
            getOrder(tableId).catch((err) => {
                if (err.response?.status === 403) return null
                throw err
            }),
            getPublicMenu(),
        ])
            .then(([tables, orderData, menuData]) => {
                if (ignore) return
                setTable(tables.find((t) => String(t.id) === String(tableId)) ?? null)
                setOrder(orderData)
                setMenu(menuData)
                setError(null)
                setNotice(null)
                setSettlement(null)
                setSettlementError(null)
                setSettlementRefreshBlocked(false)
                setShowPayment(false)
                setPendingSettlement(getPendingSettlementRequest(tableId))
            })
            .catch((err) => {
                if (ignore) return
                setTable(null)
                setOrder(null)
                setMenu([])
                setSettlement(null)
                setSettlementError(null)
                setSettlementRefreshBlocked(true)
                setShowPayment(false)
                setPendingSettlement(getPendingSettlementRequest(tableId))
                setError(apiErrorMessage(err))
            })
            .finally(() => !ignore && setLoadedTableId(String(tableId)))
        return () => {
            ignore = true
        }
    }, [tableId])

    const loading = String(loadedTableId) !== String(tableId)
    const canEdit = table?.claimedById === profile?.id
    const canEditOrder = Boolean(canEdit && order && !settlement && !pendingSettlement && !settlementRefreshBlocked)

    // Runs a change; the backend answers with the whole updated order
    const run = async (key, action, successMessage) => {
        setBusy(key)
        setError(null)
        setNotice(null)
        try {
            const updated = await action()
            setOrder(updated)
            if (successMessage) setNotice(successMessage)
        } catch (err) {
            setError(apiErrorMessage(err))
            // A dish may have gone unavailable: refresh the menu and the order's availability flags
            if (err.response?.status === 409) {
                getPublicMenu().then(setMenu).catch(() => {})
                getOrder(tableId).then(setOrder).catch(() => {})
            }
        } finally {
            setBusy(null)
        }
    }

    const addDish = (dish) => run(`add-${dish.id}`, () => addOrderItem(tableId, { menuItemId: dish.id }))
    const changeQuantity = (item, quantity) =>
        quantity < 1
            ? run(`item-${item.id}`, () => removeOrderItem(tableId, item.id))
            : run(`item-${item.id}`, () => updateOrderItem(tableId, item.id, { quantity, notes: item.notes }))
    const changeNotes = (item, notes) =>
        (notes.trim() || null) !== (item.notes ?? null) &&
        run(`item-${item.id}`, () => updateOrderItem(tableId, item.id, { quantity: item.quantity, notes }))
    const removeItem = (item) => run(`item-${item.id}`, () => removeOrderItem(tableId, item.id))
    const send = () =>
        run('send', () => sendOrderToKitchen(tableId), `Sent ${order.pendingCount} item${order.pendingCount === 1 ? '' : 's'} to the kitchen.`)

    const refreshTableAndOrder = async () => {
        const [tablesResult, orderResult] = await Promise.allSettled([getFloorPlan(), getOrder(tableId)])
        if (tablesResult.status === 'rejected') {
            throw tablesResult.reason
        }
        setTable(tablesResult.value.find((row) => String(row.id) === String(tableId)) ?? null)
        if (orderResult.status === 'fulfilled') {
            setOrder(orderResult.value)
            return orderResult.value
        }
        if (orderResult.reason.response?.status === 403) {
            setOrder(null)
            return null
        }
        throw orderResult.reason
    }

    const recordSettlement = async (request) => {
        const isRetry = pendingSettlement && String(pendingSettlement.tableId) === String(tableId)
        if (isRetry && String(pendingSettlement.request.orderId) !== String(request.orderId)) {
            setSettlementError('The saved retry belongs to a different order and will not be sent against this one.')
            return
        }

        const pending = isRetry
            ? pendingSettlement
            : { tableId: String(tableId), orderId: String(request.orderId), request }
        const originalRequest = pending.request
        setPendingSettlement(pending)
        try {
            savePendingSettlementRequest(tableId, originalRequest)
        } catch {
            // In-memory state still keeps the exact request available while this page remains open.
        }
        setSettlementBusy(true)
        setSettlementError(null)
        setError(null)
        try {
            const receipt = await settleOrder(tableId, originalRequest)
            setSettlement(receipt)
            setShowPayment(false)
            setNotice(null)
            setSettlementError(null)
            setPendingSettlement(null)
            try {
                clearPendingSettlementRequest(tableId, originalRequest.orderId)
            } catch {
                // A later reload may safely retry the same request and receive this saved receipt.
            }
            try {
                const tables = await getFloorPlan()
                setTable(tables.find((row) => String(row.id) === String(tableId)) ?? null)
            } catch {
                setNotice('Settlement recorded. Reload the floor plan to see the latest table state.')
            }
        } catch (err) {
            const status = err.response?.status
            if (!err.response || status >= 500) {
                setPendingSettlement(pending)
                try {
                    savePendingSettlementRequest(tableId, originalRequest)
                } catch {
                    // The original request remains in state for a retry in this page.
                }
                setSettlementError('The response was uncertain; this settlement may already have succeeded. Retry the same request to safely confirm it.')
            } else {
                setPendingSettlement(null)
                try {
                    clearPendingSettlementRequest(tableId, originalRequest.orderId)
                } catch {
                    // A stale saved request cannot be submitted automatically.
                }
                const message = apiErrorMessage(err)
                setSettlementError(message)
                if (status === 409) {
                    setSettlementRefreshBlocked(true)
                    try {
                        const refreshedOrder = await refreshTableAndOrder()
                        setSettlementRefreshBlocked(false)
                        if (!refreshedOrder?.id) {
                            setError(message)
                            setShowPayment(false)
                        }
                    } catch {
                        setError(`${message} Refresh the table and order before trying again.`)
                        setShowPayment(false)
                    }
                } else if (!order?.id) {
                    setError(message)
                    setShowPayment(false)
                }
            }
        } finally {
            setSettlementBusy(false)
        }
    }

    const visibleMenu = useMemo(() => {
        const query = search.trim().toLowerCase()
        return menu.filter(
            (dish) => (category === 'ALL' || dish.category === category) && (!query || dish.name.toLowerCase().includes(query)),
        )
    }, [menu, category, search])

    const categoriesInMenu = MENU_CATEGORIES.filter((c) => menu.some((dish) => dish.category === c))
    const pending = order?.items?.filter((i) => i.status === 'PENDING') ?? []
    const sent = order?.items?.filter((i) => i.status === 'SENT') ?? []
    const blocked = pending.filter((i) => !i.available)

    if (loading) {
        return (
            <>
                <AppNavbar />
                <Container className="d-flex justify-content-center py-5">
                    <Spinner animation="border" role="status" />
                </Container>
            </>
        )
    }

    return (
        <>
            <AppNavbar />

            <Container className="py-4">
                <div className="mb-3">
                    <Link to="/waiter/tables" className="small">
                        ← Floor plan
                    </Link>
                </div>
                <div className="d-flex flex-wrap align-items-baseline gap-2 mb-3">
                    <h1 className="h3 mb-0">Table {order?.tableNumber ?? table?.number}</h1>
                    {table && <span className="text-muted">{table.seats} seats</span>}
                    {order?.waiterName && <Badge bg="light" text="dark">Waiter: {order.waiterName}</Badge>}
                </div>

                {!canEdit && (
                    <Alert variant="info">
                        {table?.claimedByName
                            ? `${table.claimedByName} serves this table. You can look at the order but not change it.`
                            : 'Claim this table on the floor plan to take its order.'}
                    </Alert>
                )}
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
                {pendingSettlement && (
                    <Alert variant="warning">
                        <div className="mb-2">
                            The result for order {pendingSettlement.orderId} is unconfirmed and it may already have succeeded.
                            The original request is saved for this table and will not be sent against another order.
                        </div>
                        <Button size="sm" variant="outline-dark" onClick={() => setShowPayment(true)} disabled={settlementBusy}>
                            Retry original settlement
                        </Button>
                    </Alert>
                )}

                {settlement ? (
                    <Card>
                        <Card.Body>
                            <Card.Title className="h5">Settlement recorded</Card.Title>
                            <div className="d-flex justify-content-between border-bottom py-2">
                                <span>Bill</span>
                                <span>{formatPrice(settlement.billCents / 100)}</span>
                            </div>
                            <h2 className="h6 mt-3">Recorded payments</h2>
                            {settlement.payments.map((payment, index) => (
                                <div key={`${payment.method}-${index}`} className="d-flex justify-content-between py-1">
                                    <span>{PAYMENT_METHOD_LABELS[payment.method] ?? payment.method}</span>
                                    <span>{formatPrice(payment.amountCents / 100)}</span>
                                </div>
                            ))}
                            <div className="d-flex justify-content-between mt-2">
                                <span>Automatic tip</span>
                                <span>{formatPrice(settlement.automaticTipCents / 100)}</span>
                            </div>
                            <div className="d-flex justify-content-between">
                                <span>Additional manual tip</span>
                                <span>{formatPrice(settlement.manualTipCents / 100)}</span>
                            </div>
                            <div className="d-flex justify-content-between fw-semibold mt-1">
                                <span>Total tip</span>
                                <span>{formatPrice(settlement.totalTipCents / 100)} ({Number(settlement.tipPercentage).toFixed(2)}%)</span>
                            </div>
                            <div className="small text-muted mt-3">Recorded {new Date(settlement.settledAt).toLocaleString()}</div>
                            <Link to="/waiter/tables" className="btn btn-primary mt-3">Return to floor plan</Link>
                        </Card.Body>
                    </Card>
                ) : (
                <Row className="g-4">
                    {canEditOrder && (
                        <Col lg={7}>
                            <Card>
                                <Card.Body>
                                    <Card.Title className="h5">Menu</Card.Title>
                                    <div className="d-flex flex-wrap gap-2 mb-3">
                                        <Form.Select
                                            value={category}
                                            onChange={(e) => setCategory(e.target.value)}
                                            style={{ maxWidth: 200 }}
                                            aria-label="Category"
                                        >
                                            <option value="ALL">All categories</option>
                                            {categoriesInMenu.map((c) => (
                                                <option key={c} value={c}>
                                                    {CATEGORY_LABELS[c]}
                                                </option>
                                            ))}
                                        </Form.Select>
                                        <Form.Control
                                            type="search"
                                            placeholder="Search dishes"
                                            value={search}
                                            onChange={(e) => setSearch(e.target.value)}
                                            style={{ maxWidth: 240 }}
                                            aria-label="Search dishes"
                                        />
                                    </div>
                                    {visibleMenu.length === 0 ? (
                                        <p className="text-muted mb-0">No dishes found.</p>
                                    ) : (
                                        <div className="d-flex flex-column">
                                            {visibleMenu.map((dish) => (
                                                <div key={dish.id} className="d-flex align-items-center gap-2 py-2 border-bottom">
                                                    <div className="flex-grow-1">
                                                        <div className="fw-semibold">{dish.name}</div>
                                                        <div className="small text-muted">{CATEGORY_LABELS[dish.category]}</div>
                                                    </div>
                                                    <span className="text-nowrap">{formatPrice(dish.price)}</span>
                                                    <Button
                                                        size="sm"
                                                        onClick={() => addDish(dish)}
                                                        disabled={busy === `add-${dish.id}`}
                                                        aria-label={`Add ${dish.name}`}
                                                    >
                                                        {busy === `add-${dish.id}` ? <Spinner size="sm" animation="border" /> : '+ Add'}
                                                    </Button>
                                                </div>
                                            ))}
                                        </div>
                                    )}
                                </Card.Body>
                            </Card>
                        </Col>
                    )}

                    <Col lg={canEditOrder ? 5 : 12}>
                        <Card className="position-sticky" style={{ top: 16 }}>
                            <Card.Body>
                                <Card.Title className="h5">Order</Card.Title>

                                {!order ? (
                                    <p className="text-muted">There is no open order available to you for this table.</p>
                                ) : order.items.length === 0 ? (
                                    <p className="text-muted">Nothing ordered yet.{canEditOrder && ' Add dishes from the menu.'}</p>
                                ) : (
                                    <>
                                        {pending.length > 0 && (
                                            <section className="mb-3">
                                                <h2 className="h6 text-uppercase text-muted">Not sent yet ({pending.length})</h2>
                                                {pending.map((item) => (
                                                    <PendingItem
                                                        key={item.id}
                                                        item={item}
                                                        editable={canEditOrder}
                                                        busy={busy === `item-${item.id}`}
                                                        onQuantity={(q) => changeQuantity(item, q)}
                                                        onNotes={(notes) => changeNotes(item, notes)}
                                                        onRemove={() => removeItem(item)}
                                                    />
                                                ))}
                                            </section>
                                        )}
                                        {sent.length > 0 && (
                                            <section className="mb-3">
                                                <h2 className="h6 text-uppercase text-muted">Sent to kitchen ({sent.length})</h2>
                                                {sent.map((item) => (
                                                    <div key={item.id} className="d-flex gap-2 py-2 border-bottom">
                                                        <div className="flex-grow-1">
                                                            <div>
                                                                {item.quantity} × {item.name}
                                                            </div>
                                                            {item.notes && <div className="small text-muted">{item.notes}</div>}
                                                        </div>
                                                        <div className="text-end">
                                                            <div className="text-nowrap">{formatPrice(item.lineTotal)}</div>
                                                            <div className="small text-muted">{formatTime(item.sentAt)}</div>
                                                        </div>
                                                    </div>
                                                ))}
                                            </section>
                                        )}
                                        <div className="d-flex justify-content-between fw-semibold fs-5 mb-3">
                                            <span>Total</span>
                                            <span>{formatPrice(order.total)}</span>
                                        </div>
                                    </>
                                )}

                                {canEditOrder && (
                                    <>
                                        {blocked.length > 0 && (
                                            <Alert variant="warning" className="small">
                                                {blocked.map((i) => i.name).join(', ')} {blocked.length === 1 ? 'is' : 'are'} no longer
                                                available. Remove {blocked.length === 1 ? 'it' : 'them'} before sending.
                                            </Alert>
                                        )}
                                        <Button
                                            className="w-100"
                                            size="lg"
                                            onClick={send}
                                            disabled={pending.length === 0 || blocked.length > 0 || busy === 'send'}
                                        >
                                            {busy === 'send' && <Spinner size="sm" animation="border" className="me-2" />}
                                            Send to kitchen{pending.length > 0 && ` (${pending.length})`}
                                        </Button>
                                        {order.items.length > 0 && (
                                            <>
                                                <Button
                                                    className="w-100 mt-2"
                                                    variant="outline-dark"
                                                    onClick={() => setShowPayment(true)}
                                                    disabled={order.id == null || pending.length > 0 || blocked.length > 0 || sent.length === 0 || busy !== null}
                                                >
                                                    Settle check
                                                </Button>
                                                {pending.length > 0 && <div className="small text-muted text-center mt-2">Send all items to the kitchen before settling.</div>}
                                            </>
                                        )}
                                    </>
                                )}
                            </Card.Body>
                        </Card>
                    </Col>
                </Row>
                )}
            </Container>
            {showPayment && (order || pendingSettlement) && (
                <PaymentModal
                    show
                    onHide={() => {
                        setShowPayment(false)
                        setSettlementError(null)
                    }}
                    onSettle={recordSettlement}
                    orderId={pendingSettlement?.request.orderId ?? order?.id}
                    pendingRequest={pendingSettlement?.request}
                    submitting={settlementBusy}
                    settlementError={settlementError}
                    billAmount={pendingSettlement ? pendingSettlement.request.expectedBillCents / 100 : order?.total}
                    tableNumber={order?.tableNumber ?? table?.number}
                />
            )}
        </>
    )
}

function PendingItem({ item, editable, busy, onQuantity, onNotes, onRemove }) {
    const [notes, setNotes] = useState(item.notes ?? '')

    return (
        <div className={`py-2 border-bottom ${item.available ? '' : 'text-danger'}`}>
            <div className="d-flex align-items-center gap-2">
                <div className="flex-grow-1">
                    <div className="fw-semibold">{item.name}</div>
                    {!item.available && (
                        <Badge bg="danger" className="mt-1">
                            No longer available
                        </Badge>
                    )}
                </div>
                {editable ? (
                    <ButtonGroup size="sm" aria-label={`Quantity of ${item.name}`}>
                        <Button variant="outline-dark" onClick={() => onQuantity(item.quantity - 1)} disabled={busy} aria-label="One less">
                            −
                        </Button>
                        <Button variant="outline-dark" disabled style={{ minWidth: 36, opacity: 1 }}>
                            {busy ? <Spinner size="sm" animation="border" /> : item.quantity}
                        </Button>
                        <Button variant="outline-dark" onClick={() => onQuantity(item.quantity + 1)} disabled={busy} aria-label="One more">
                            +
                        </Button>
                    </ButtonGroup>
                ) : (
                    <span>× {item.quantity}</span>
                )}
                <span className="text-nowrap text-end" style={{ minWidth: 84 }}>
                    {formatPrice(item.lineTotal)}
                </span>
            </div>
            {editable ? (
                <div className="d-flex gap-2 mt-1">
                    <Form.Control
                        size="sm"
                        placeholder="Note for the kitchen"
                        value={notes}
                        maxLength={200}
                        onChange={(e) => setNotes(e.target.value)}
                        onBlur={() => onNotes(notes)}
                        onKeyDown={(e) => e.key === 'Enter' && e.currentTarget.blur()}
                        aria-label={`Note for ${item.name}`}
                    />
                    <Button size="sm" variant="link" className="text-danger" onClick={onRemove} disabled={busy}>
                        Remove
                    </Button>
                </div>
            ) : (
                item.notes && <div className="small text-muted">{item.notes}</div>
            )}
        </div>
    )
}

function formatTime(instant) {
    return instant ? new Date(instant).toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' }) : ''
}
