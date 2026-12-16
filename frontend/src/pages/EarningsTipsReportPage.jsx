import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, Button, Card, Col, Container, Form, InputGroup, Row, Spinner, Table } from 'react-bootstrap'
import { apiErrorMessage } from '../api/client'
import { getEarningsTipsReport } from '../api/reports'
import AppNavbar from '../components/AppNavbar'
import './EarningsTipsReportPage.css'
import {
    calculateAverageBillCents,
    calculatePercentage,
    calculateTipRate,
    formatReportDate,
    MIN_REPORT_START_DATE,
    parseReportDate,
    validateEarningsTipsDateRange,
} from '../utils/report'

const formatCents = (cents) => new Intl.NumberFormat('ro-RO', {
    style: 'currency',
    currency: 'RON',
}).format(cents / 100)

const paymentMethodLabel = (method) => ({
    CASH: 'Cash',
    CARD: 'Card',
    VOUCHER: 'Voucher',
}[method] ?? method)

function ShareBar({ label, amountCents, totalCents }) {
    const percentage = calculatePercentage(amountCents, totalCents)

    return (
        <div className="mb-3">
            <div className="d-flex justify-content-between gap-3 mb-1">
                <span className="fw-semibold">{label}</span>
                <span className="text-end">{formatCents(amountCents)} · {percentage}%</span>
            </div>
            <div
                className="progress"
                role="progressbar"
                aria-label={`${label} share`}
                aria-valuemin={0}
                aria-valuemax={100}
                aria-valuenow={percentage}
            >
                <div className="progress-bar" style={{ width: `${percentage}%` }} />
            </div>
        </div>
    )
}

function ReceivedBreakdown({ salesCents, tipsCents, totalReceivedCents }) {
    if (totalReceivedCents <= 0) {
        return <p className="text-muted mb-0">No received amount was recorded, so a share cannot be calculated.</p>
    }

    const salesPercentage = calculatePercentage(salesCents, totalReceivedCents)
    const tipsPercentage = calculatePercentage(tipsCents, totalReceivedCents)

    return (
        <>
            <p className="text-muted">Sales and recorded tips as portions of total received ({formatCents(totalReceivedCents)}).</p>
            <div
                className="progress mb-3"
                role="img"
                aria-label={`Total received: sales ${formatCents(salesCents)} (${salesPercentage}%), tips ${formatCents(tipsCents)} (${tipsPercentage}%).`}
            >
                <div className="progress-bar received-breakdown-sales" style={{ width: `${salesPercentage}%` }} />
                <div className="progress-bar received-breakdown-tips" style={{ width: `${tipsPercentage}%` }} />
            </div>
            <Row className="g-3">
                <Col sm={6}>
                    <div className="d-flex align-items-center gap-2 mb-1">
                        <span className="badge received-breakdown-sales-badge">Sales</span>
                        <span className="fw-semibold">{formatCents(salesCents)}</span>
                    </div>
                    <small className="text-muted">{salesPercentage}% of total received</small>
                </Col>
                <Col sm={6}>
                    <div className="d-flex align-items-center gap-2 mb-1">
                        <span className="badge received-breakdown-tips-badge">Tips</span>
                        <span className="fw-semibold">{formatCents(tipsCents)}</span>
                    </div>
                    <small className="text-muted">{tipsPercentage}% of total received</small>
                </Col>
            </Row>
        </>
    )
}

function DateField({ id, label, value, onChange, calendarRef, calendarValue, min, max, onCalendarChange, invalid }) {
    const openCalendar = () => {
        const calendar = calendarRef.current
        if (typeof calendar?.showPicker === 'function') calendar.showPicker()
        else calendar?.click()
    }

    return (
        <Form.Group controlId={id}>
            <Form.Label>{label}</Form.Label>
            <InputGroup>
                <Form.Control
                    type="text"
                    inputMode="numeric"
                    placeholder="DD/MM/YYYY"
                    pattern="\d{2}/\d{2}/\d{4}"
                    value={value}
                    onChange={onChange}
                    isInvalid={invalid}
                    aria-describedby={`${id}-format`}
                    required
                />
                <Button type="button" variant="outline-secondary" onClick={openCalendar} aria-label={`Open ${label.toLowerCase()} calendar`}>
                    Calendar
                </Button>
            </InputGroup>
            <Form.Text id={`${id}-format`} muted>Enter day/month/year.</Form.Text>
            <input
                ref={calendarRef}
                className="visually-hidden"
                type="date"
                value={calendarValue}
                min={min}
                max={max || undefined}
                onChange={onCalendarChange}
                aria-hidden="true"
                tabIndex={-1}
            />
        </Form.Group>
    )
}

export default function EarningsTipsReportPage() {
    const [startDate, setStartDate] = useState('')
    const [endDate, setEndDate] = useState('')
    const [report, setReport] = useState(null)
    const [loading, setLoading] = useState(false)
    const [dateError, setDateError] = useState(null)
    const [error, setError] = useState(null)
    const startCalendarRef = useRef(null)
    const endCalendarRef = useRef(null)

    const updateDate = (setter) => (event) => {
        setter(event.target.value)
        setDateError(null)
        setError(null)
        setReport(null)
    }

    const updateFromCalendar = (setter) => (event) => {
        setter(formatReportDate(event.target.value))
        setDateError(null)
        setError(null)
        setReport(null)
    }

    const startIsoDate = parseReportDate(startDate) ?? ''
    const endIsoDate = parseReportDate(endDate) ?? ''

    const handleSubmit = async (event) => {
        event.preventDefault()
        const validationError = validateEarningsTipsDateRange(startDate, endDate)
        setDateError(validationError)
        setError(null)
        setReport(null)
        if (validationError) return

        setLoading(true)
        try {
            setReport(await getEarningsTipsReport(startIsoDate, endIsoDate))
        } catch (requestError) {
            setError(apiErrorMessage(requestError))
        } finally {
            setLoading(false)
        }
    }

    const paymentMethods = report?.paymentMethods ?? []
    const totalTenderCents = paymentMethods.reduce((total, payment) => total + payment.amountCents, 0)
    const totalReceivedCents = report
        ? report.totalPaymentsReceivedCents ?? report.totalSalesCents + report.totalTipsCents
        : 0
    const averageBillCents = report
        ? calculateAverageBillCents(report.totalSalesCents, report.settlementCount)
        : null
    const tipRatePercentage = report
        ? calculateTipRate(report.tippedSettlementCount, report.settlementCount)
        : null

    return (
        <>
            <div className="report-no-print"><AppNavbar /></div>
            <Container as="main" className="earnings-report-container py-4">
                <div className="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-4 report-page-header">
                    <div>
                        <h1 className="h3 mb-1">Earnings &amp; tips report</h1>
                        <p className="text-muted mb-0">Settlement totals and recorded payment breakdowns.</p>
                    </div>
                    <div className="d-flex flex-wrap gap-2 report-no-print">
                        <Button as={Link} to="/manager" variant="outline-secondary">Back to manager dashboard</Button>
                    </div>
                </div>

                <Card className="mb-4 report-controls">
                    <Card.Body>
                        <Card.Title className="h5">Choose report dates</Card.Title>
                        <p className="text-muted">
                            Select an inclusive date range. Start dates are available from 01/12/2026 onward.
                        </p>
                        {dateError && <Alert variant="warning" role="alert">{dateError}</Alert>}
                        {error && <Alert variant="danger" role="alert">{error}</Alert>}

                        <Form onSubmit={handleSubmit} noValidate>
                            <Row className="g-3 align-items-end">
                                <Col md={4}>
                                    <DateField
                                        id="earnings-report-start-date"
                                        label="Start date"
                                        value={startDate}
                                        onChange={updateDate(setStartDate)}
                                        calendarRef={startCalendarRef}
                                        calendarValue={startIsoDate}
                                        min={MIN_REPORT_START_DATE}
                                        max={endIsoDate}
                                        onCalendarChange={updateFromCalendar(setStartDate)}
                                        invalid={Boolean(dateError)}
                                    />
                                </Col>
                                <Col md={4}>
                                    <DateField
                                        id="earnings-report-end-date"
                                        label="End date"
                                        value={endDate}
                                        onChange={updateDate(setEndDate)}
                                        calendarRef={endCalendarRef}
                                        calendarValue={endIsoDate}
                                        min={startIsoDate || MIN_REPORT_START_DATE}
                                        onCalendarChange={updateFromCalendar(setEndDate)}
                                        invalid={Boolean(dateError)}
                                    />
                                </Col>
                                <Col md={4} className="d-grid gap-2">
                                    <Button type="submit" disabled={loading}>
                                        {loading && <Spinner size="sm" animation="border" className="me-2" />}
                                        Generate report
                                    </Button>
                                    <Button
                                        type="button"
                                        variant="primary"
                                        disabled={!report || loading}
                                        onClick={() => window.print()}
                                    >
                                        Print / Save as PDF
                                    </Button>
                                </Col>
                            </Row>
                        </Form>
                    </Card.Body>
                </Card>

                {loading ? (
                    <div className="d-flex justify-content-center py-4" role="status">
                        <Spinner animation="border" className="me-2" />
                        <span>Generating report…</span>
                    </div>
                ) : report ? (
                    <section className="earnings-report-paper" aria-labelledby="earnings-report-title">
                        <header className="earnings-report-paper-header">
                            <div>
                                <p className="report-preview-label text-uppercase small fw-semibold text-muted mb-1">
                                    Report preview
                                </p>
                                <h2 id="earnings-report-title" className="h3 mb-1">Earnings &amp; tips report</h2>
                            </div>
                            <p className="earnings-report-period mb-0">
                                {formatReportDate(report.startDate)} through {formatReportDate(report.endDate)}
                            </p>
                        </header>
                        <Row className="g-3 mb-4 report-summary-grid">
                            <Col md={6} lg={4}>
                                <Card className="h-100 report-card report-summary-card">
                                    <Card.Body>
                                        <Card.Subtitle className="text-muted mb-2">Total sales</Card.Subtitle>
                                        <Card.Title className="mb-0">{formatCents(report.totalSalesCents)}</Card.Title>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col md={6} lg={4}>
                                <Card className="h-100 report-card report-summary-card">
                                    <Card.Body>
                                        <Card.Subtitle className="text-muted mb-2">Total tips</Card.Subtitle>
                                        <Card.Title className="mb-0">{formatCents(report.totalTipsCents)}</Card.Title>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col md={6} lg={4}>
                                <Card className="h-100 report-card report-summary-card">
                                    <Card.Body>
                                        <Card.Subtitle className="text-muted mb-2">Total received</Card.Subtitle>
                                        <Card.Title className="mb-0">{formatCents(totalReceivedCents)}</Card.Title>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col md={6} lg={4}>
                                <Card className="h-100 report-card report-summary-card">
                                    <Card.Body>
                                        <Card.Subtitle className="text-muted mb-2">Settled orders</Card.Subtitle>
                                        <Card.Title className="mb-1">{report.settlementCount}</Card.Title>
                                        <Card.Text className="text-muted mb-0">Each settlement is counted once.</Card.Text>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col md={6} lg={4}>
                                <Card className="h-100 report-card report-summary-card">
                                    <Card.Body>
                                        <Card.Subtitle className="text-muted mb-2">Average bill per settled order</Card.Subtitle>
                                        <Card.Title className="mb-1">
                                            {averageBillCents === null ? '—' : formatCents(averageBillCents)}
                                        </Card.Title>
                                        <Card.Text className="text-muted mb-0">Total sales divided by settled orders.</Card.Text>
                                    </Card.Body>
                                </Card>
                            </Col>
                            <Col md={6} lg={4}>
                                <Card className="h-100 report-card report-summary-card">
                                    <Card.Body>
                                        <Card.Subtitle className="text-muted mb-2">Tip rate</Card.Subtitle>
                                        <Card.Title className="mb-1">
                                            {tipRatePercentage === null ? '—' : `${tipRatePercentage.toFixed(1)}%`}
                                        </Card.Title>
                                        <Card.Text className="text-muted mb-0">
                                            {report.tippedSettlementCount} of {report.settlementCount} settled orders recorded a tip.
                                        </Card.Text>
                                    </Card.Body>
                                </Card>
                            </Col>
                        </Row>

                        {report.staff.length === 0 ? (
                            <Alert variant="info" className="report-empty-state">
                                No settlements were recorded for the selected date range.
                            </Alert>
                        ) : (
                            <>
                                <Row className="g-3 mb-4 report-charts-grid">
                                    <Col lg={6}>
                                        <Card className="h-100 report-card report-chart-card">
                                            <Card.Body>
                                                <Card.Title className="h5">Sales contribution by staff</Card.Title>
                                                <p className="text-muted">Share of total settled bill sales.</p>
                                                {report.staff.map((member) => (
                                                    <ShareBar
                                                        key={member.staffId}
                                                        label={member.staffName}
                                                        amountCents={member.salesCents}
                                                        totalCents={report.totalSalesCents}
                                                    />
                                                ))}
                                            </Card.Body>
                                        </Card>
                                    </Col>
                                    <Col lg={6}>
                                        <Card className="h-100 report-card report-chart-card">
                                            <Card.Body>
                                                <Card.Title className="h5">Payment-method share</Card.Title>
                                                <p className="text-muted">
                                                    Tender totals are amounts recorded on payment rows by method. They include automatic overpayments;
                                                    separately entered manual cash tips are included in tips, not assigned to a tender method.
                                                </p>
                                                {paymentMethods.length === 0 ? (
                                                    <p className="mb-0">No payment tenders were recorded.</p>
                                                ) : paymentMethods.map((payment) => (
                                                    <ShareBar
                                                        key={payment.method}
                                                        label={paymentMethodLabel(payment.method)}
                                                        amountCents={payment.amountCents}
                                                        totalCents={totalTenderCents}
                                                    />
                                                ))}
                                            </Card.Body>
                                        </Card>
                                    </Col>
                                    <Col lg={6}>
                                        <Card className="h-100 report-card report-chart-card">
                                            <Card.Body>
                                                <Card.Title className="h5">Sales and tips within total received</Card.Title>
                                                <p className="text-muted">
                                                    Total received is sales plus recorded tips. Tips include automatic overpayments and separately entered manual tips.
                                                </p>
                                                <ReceivedBreakdown
                                                    salesCents={report.totalSalesCents}
                                                    tipsCents={report.totalTipsCents}
                                                    totalReceivedCents={totalReceivedCents}
                                                />
                                            </Card.Body>
                                        </Card>
                                    </Col>
                                </Row>

                                <Card className="report-card report-staff-table-card">
                                    <Card.Body>
                                        <Card.Title className="h5">Sales and tips by settling staff member</Card.Title>
                                        <Table responsive hover className="align-middle mb-0 report-staff-table">
                                            <thead>
                                                <tr>
                                                    <th scope="col">Staff member</th>
                                                    <th scope="col" className="text-end">Sales</th>
                                                    <th scope="col" className="text-end">Tips</th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                {report.staff.map((member) => (
                                                    <tr key={member.staffId}>
                                                        <th scope="row">{member.staffName}</th>
                                                        <td className="text-end">{formatCents(member.salesCents)}</td>
                                                        <td className="text-end">{formatCents(member.tipsCents)}</td>
                                                    </tr>
                                                ))}
                                            </tbody>
                                        </Table>
                                    </Card.Body>
                                </Card>
                            </>
                        )}
                    </section>
                ) : (
                    <p className="text-muted report-no-print">
                        Choose a date range and generate a report to view settlement totals.
                    </p>
                )}
            </Container>
        </>
    )
}