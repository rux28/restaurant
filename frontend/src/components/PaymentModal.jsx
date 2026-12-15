import { useMemo, useState } from 'react'
import { Alert, Button, Form, Modal } from 'react-bootstrap'
import { formatPrice } from '../constants/menu'
import { calculatePaymentSummary, PAYMENT_METHOD_LABELS } from '../utils/payment'

const newPayment = () => ({ method: 'CASH', amount: '' })

export default function PaymentModal({ show, onHide, onSettle, billAmount, tableNumber }) {
    const [payments, setPayments] = useState([newPayment()])
    const [manualTip, setManualTip] = useState('')
    const summary = useMemo(() => calculatePaymentSummary(billAmount, payments, manualTip), [billAmount, payments, manualTip])

    const updatePayment = (index, key, value) =>
        setPayments((rows) => rows.map((row, rowIndex) => (rowIndex === index ? { ...row, [key]: value } : row)))

    const submit = (event) => {
        event.preventDefault()
        if (summary.canFinalize) onSettle(payments, summary)
    }

    return (
        <Modal show={show} onHide={onHide} centered>
            <Form onSubmit={submit}>
                <Modal.Header closeButton>
                    <Modal.Title className="h5">Settle check · Table {tableNumber}</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    <Alert variant="warning" className="small">
                        Frontend-only prototype: this records the settlement in this browser tab only. It does not charge a
                        card, update the backend, or release the table.
                    </Alert>

                    <div className="d-flex justify-content-between fw-semibold fs-5 mb-3">
                        <span>Bill total</span>
                        <span>{formatPrice(summary.billCents == null ? billAmount : summary.billCents / 100)}</span>
                    </div>

                    <div className="d-flex justify-content-between align-items-center mb-2">
                        <h2 className="h6 mb-0">Payments</h2>
                        <Button type="button" size="sm" variant="outline-dark" onClick={() => setPayments((rows) => [...rows, newPayment()])}>
                            Split payment
                        </Button>
                    </div>
                    {payments.map((payment, index) => (
                        <div key={index} className="row g-2 align-items-end mb-2">
                            <Form.Group className="col-7">
                                <Form.Label className="small">Method {index + 1}</Form.Label>
                                <Form.Select
                                    value={payment.method}
                                    onChange={(event) => updatePayment(index, 'method', event.target.value)}
                                    aria-label={`Payment method ${index + 1}`}
                                >
                                    {Object.entries(PAYMENT_METHOD_LABELS).map(([method, label]) => (
                                        <option key={method} value={method}>{label}</option>
                                    ))}
                                </Form.Select>
                            </Form.Group>
                            <Form.Group className="col">
                                <Form.Label className="small">Amount (RON)</Form.Label>
                                <Form.Control
                                    type="number"
                                    min="0.01"
                                    step="0.01"
                                    inputMode="decimal"
                                    value={payment.amount}
                                    onChange={(event) => updatePayment(index, 'amount', event.target.value)}
                                    aria-label={`Payment amount ${index + 1}`}
                                    required
                                />
                            </Form.Group>
                            {payments.length > 1 && (
                                <div className="col-auto">
                                    <Button
                                        type="button"
                                        size="sm"
                                        variant="outline-danger"
                                        onClick={() => setPayments((rows) => rows.filter((_, rowIndex) => rowIndex !== index))}
                                        aria-label={`Remove payment ${index + 1}`}
                                    >
                                        Remove
                                    </Button>
                                </div>
                            )}
                        </div>
                    ))}

                    <div className="d-flex justify-content-between border-top pt-2 mt-3">
                        <span>Payment amounts</span>
                        <span>{formatPrice(summary.totalPaidCents / 100)}</span>
                    </div>
                    <div className="d-flex justify-content-between text-muted small mt-1">
                        <span>Automatic tip (amount above bill)</span>
                        <span>{formatPrice(summary.automaticTipCents / 100)}</span>
                    </div>
                    <Form.Group className="mt-3">
                        <Form.Label>Additional manual tip (RON)</Form.Label>
                        <Form.Control
                            type="number"
                            min="0"
                            step="0.01"
                            inputMode="decimal"
                            value={manualTip}
                            onChange={(event) => setManualTip(event.target.value)}
                            aria-label="Additional manual tip"
                        />
                        <Form.Text className="text-muted">Add a cash tip separately, for example when the bill was paid by card.</Form.Text>
                    </Form.Group>
                    <div className="d-flex justify-content-between mt-3">
                        <span>Total tip</span>
                        <span>{formatPrice(summary.totalTipCents / 100)} ({summary.tipPercent.toFixed(2)}%)</span>
                    </div>
                    <div className="d-flex justify-content-between small text-muted mt-1">
                        <span>Total received including manual tip</span>
                        <span>{formatPrice((summary.totalPaidCents + (summary.manualTipCents ?? 0)) / 100)}</span>
                    </div>

                    {!summary.amountsValid && <Alert variant="danger" className="small mt-3 mb-0">Enter valid non-negative amounts for every payment and tip.</Alert>}
                    {summary.amountsValid && summary.underpaid && (
                        <Alert variant="info" className="small mt-3 mb-0">
                            {formatPrice((summary.billCents - summary.totalPaidCents) / 100)} still due before this check can be recorded as paid.
                        </Alert>
                    )}
                    {summary.automaticTipCents > 0 && (
                        <p className="small text-muted mt-2 mb-0">Any amount received above the bill is recorded as tip, not change.</p>
                    )}
                </Modal.Body>
                <Modal.Footer>
                    <Button type="button" variant="outline-dark" onClick={onHide}>Cancel</Button>
                    <Button type="submit" disabled={!summary.canFinalize}>Record settlement locally</Button>
                </Modal.Footer>
            </Form>
        </Modal>
    )
}