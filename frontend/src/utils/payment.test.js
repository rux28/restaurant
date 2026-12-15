import assert from 'node:assert/strict'
import test from 'node:test'
import {
    calculatePaymentSummary,
    createSettlementRequest,
    clearPendingSettlementRequest,
    getPendingSettlementRequest,
    savePendingSettlementRequest,
} from './payment.js'

function createMemoryStorage() {
    const values = new Map()
    return {
        getItem(key) {
            return values.get(key) ?? null
        },
        setItem(key, value) {
            values.set(key, String(value))
        },
    }
}

test('calculates split payments, automatic tip, and additional manual tip in cents', () => {
    const payments = [
        { method: 'CASH', amount: '40.10' },
        { method: 'CARD', amount: '61.15' },
    ]
    const summary = calculatePaymentSummary('100.25', payments, '4.25')

    assert.equal(summary.billCents, 10025)
    assert.deepEqual(summary.paymentCents, [4010, 6115])
    assert.equal(summary.automaticTipCents, 100)
    assert.equal(summary.manualTipCents, 425)
    assert.equal(summary.totalTipCents, 525)
    assert.equal(summary.tipPercent, (525 / 10025) * 100)
    assert.equal(summary.canFinalize, true)
})

test('allows an exact split with a zero manual tip', () => {
    const summary = calculatePaymentSummary(28.5, [{ amount: '12.25' }, { amount: '16.25' }])

    assert.equal(summary.totalPaidCents, 2850)
    assert.equal(summary.totalTipCents, 0)
    assert.equal(summary.canFinalize, true)
})

test('does not finalize an underpaid bill', () => {
    const summary = calculatePaymentSummary(20, [{ amount: '10' }])

    assert.equal(summary.underpaid, true)
    assert.equal(summary.canFinalize, false)
})

test('rejects invalid payment and manual tip amounts', () => {
    for (const [amount, manualTip] of [['nope', ''], ['-1', ''], ['20', '-0.01'], ['20', 'not money']]) {
        const summary = calculatePaymentSummary(20, [{ amount }], manualTip)
        assert.equal(summary.amountsValid, false)
        assert.equal(summary.canFinalize, false)
    }
})

test('rejects payment amounts with more than two decimal places', () => {
    const summary = calculatePaymentSummary(10, [{ amount: '10.001' }])

    assert.equal(summary.amountsValid, false)
    assert.equal(summary.canFinalize, false)
})

test('builds the cent-based settlement API request from preview values', () => {
    const payments = [
        { method: 'CASH', amount: '40.10' },
        { method: 'CARD', amount: '61.15' },
    ]
    const summary = calculatePaymentSummary('100.25', payments, '4.25')

    assert.deepEqual(createSettlementRequest({ orderId: 91, payments, summary }), {
        orderId: 91,
        expectedBillCents: 10025,
        payments: [
            { method: 'CASH', amountCents: 4010 },
            { method: 'CARD', amountCents: 6115 },
        ],
        manualTipCents: 425,
    })
})

test('retains the original pending settlement request until explicitly cleared', () => {
    const storage = createMemoryStorage()
    const request = {
        orderId: 91,
        expectedBillCents: 10025,
        payments: [{ method: 'CARD', amountCents: 10500 }],
        manualTipCents: 25,
    }

    savePendingSettlementRequest(7, request, storage)

    assert.deepEqual(getPendingSettlementRequest('7', storage), {
        tableId: '7',
        orderId: '91',
        request,
    })
    clearPendingSettlementRequest(7, 91, storage)
    assert.equal(getPendingSettlementRequest(7, storage), null)
})
