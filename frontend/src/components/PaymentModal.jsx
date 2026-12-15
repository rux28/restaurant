import { useMemo, useState } from 'react'
import { Alert, Button, Form, Modal, Spinner } from 'react-bootstrap'
import { formatPrice } from '../constants/menu'
import {
    calculatePaymentSummary,
    createSettlementRequest,
    MAX_PAYMENT_ROWS,
    PAYMENT_METHOD_LABELS,
} from '../utils/payment'

const newPayment = () => ({ method: 'CASH', amount: '' })

const amountInput = (cents) => (Number.isSafeInteger(cents) ? (cents / 100).toFixed(2) : '')

const paymentsFromRequest = (request) =>
    request?.payments?.map(({ method, amountCents }) => ({ method, amount: amountInput(amountCents) })) ?? [newPayment()]

export default function PaymentModal({
    show,
    onHide,
    onSettle,
    billAmount,
    tableNumber,
    orderId,
    pendingRequest,
    submitting = false,
    settlementError,
}) {
    const [payments, setPayments] = useState(() => paymentsFromRequest(pendingRequest))
    const [manualTip, setManualTip] = useState(() => amountInput(pendingRequest?.manualTipCents) || '')
    const [localError, setLocalError] = useState(null)
    const retrying = Boolean(pendingRequest)
    const previewBillAmount = retrying ? pendingRequest.expectedBillCents / 100 : billAmount
    const summary = useMemo(
        () => calculatePaymentSummary(previewBillAmount, payments, manualTip),
        [previewBillAmount, payments, manualTip],
    )

    const updatePayment = (index, key, value) => {
        setLocalError(null)
        setPayments((rows) => rows.map((row, rowIndex) => (rowIndex === index ? { ...row, [key]: value } : row)))
    }

    const submit = (event) => {
        event.preventDefault()
        if (submitting) return
        if (pendingRequest) {
            onSettle(pendingRequest)
            return
        }
        if (!summary.canFinalize) return
        try {
            onSettle(createSettlementRequest({ orderId, payments, summary }))
        } catch (error) {
            setLocalError(error.message)
        }
    }

    return (
        <Modal show={show} onHide={onHide} centered>
            <Form onSubmit={submit}>
                <Modal.Header closeButton>
                    <Modal.Title className="h5">{retrying ? 'Retry settlement' : 'Settle check'} · Table {tableNumber}</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    <Alert variant="warning" className="small">
                        This records payment amounts only; no card transaction is processed.
                    </Alert>
                    {retrying && (
                        <Alert variant="warning" className="small">
                            The previous response was uncertain and this settlement may already have succeeded. Retrying sends
                            the same order and payment amounts so the server can safely return its saved receipt. You can close
                            this window; the retry will remain available for this table.
                        </Alert>
                    )}
                    {settlementError && <Alert variant="danger" className="small">{settlementError}</Alert>}
                    {localError && <Alert variant="danger" className="small">{localError}</Alert>}

                    <div className="d-flex justify-content-between fw-semibold fs-5 mb-3">
                        <span>Bill total</span>
                        <span>{formatPrice(summary.billCents == null ? previewBillAmount : summary.billCents / 100)}</span>
                    </div>

                    <div className="d-flex justify-content-between align-items-center mb-2">
                        <h2 className="h6 mb-0">Payments</h2>
                        <Button
                            type="button"
                            size="sm"
                            variant="outline-dark"
                            onClick={() => setPayments((rows) => [...rows, newPayment()])}
                            disabled={retrying || submitting || payments.length >= MAX_PAYMENT_ROWS}
                        >
                            Split payment
                        </Button>
                    </div>
                    {payments.length >= MAX_PAYMENT_ROWS && (
                        <p className="small text-muted">A check can be split into at most {MAX_PAYMENT_ROWS} payments.</p>
                    )}
                    {payments.map((payment, index) => (
                        <div key={index} className="row g-2 align-items-end mb-2">
                            <Form.Group className="col-7">
                                <Form.Label className="small">Method {index + 1}</Form.Label>
                                <Form.Select
                                    value={payment.method}
                                    onChange={(event) => updatePayment(index, 'method', event.target.value)}
                                    aria-label={`Payment method ${index + 1}`}
                                    disabled={retrying || submitting}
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
                                    disabled={retrying || submitting}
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
                                        disabled={retrying || submitting}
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
                            onChange={(event) => {
                                setLocalError(null)
                                setManualTip(event.target.value)
                            }}
                            aria-label="Additional manual tip"
                            disabled={retrying || submitting}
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

                    {!retrying && !summary.amountsValid && (
                        <Alert variant="danger" className="small mt-3 mb-0">
                            Enter positive payment amounts and a non-negative tip, using no more than two decimal places.
                        </Alert>
                    )}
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
                    <Button type="button" variant="outline-dark" onClick={onHide} disabled={submitting}>Close</Button>
                    <Button type="submit" disabled={submitting || (!retrying && !summary.canFinalize)}>
                        {submitting && <Spinner size="sm" animation="border" className="me-2" />}
                        {retrying ? 'Retry same settlement' : 'Record settlement'}
                    </Button>
                </Modal.Footer>
            </Form>
        </Modal>
    )
}