import assert from 'node:assert/strict'
import test from 'node:test'
import {
    calculatePaymentSummary,
    createSettlementRecord,
    getLatestTableSettlement,
    getLocalSettlement,
    saveLocalSettlement,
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

test('creates and stores a local settlement matched to table and order', () => {
    const storage = createMemoryStorage()
    const payments = [{ method: 'CARD', amount: '22.50' }]
    const summary = calculatePaymentSummary(20, payments, '1.50')
    const record = createSettlementRecord({ tableId: 7, orderId: 91, payments, summary, paidAt: '2026-01-02T03:04:05.000Z' })

    saveLocalSettlement(record, storage)

    assert.equal(record.totalTipCents, 400)
    assert.deepEqual(getLocalSettlement('7', '91', storage), record)
    assert.equal(getLocalSettlement(7, 92, storage), null)
    assert.deepEqual(getLatestTableSettlement(7, storage), record)
})

test('replaces a duplicate table/order record and keeps the newest table settlement', () => {
    const storage = createMemoryStorage()
    const first = { tableId: '1', orderId: '10', paidAt: '2026-01-01T00:00:00.000Z' }
    const replacement = { ...first, paidAt: '2026-01-02T00:00:00.000Z' }
    const nextOrder = { tableId: '1', orderId: '11', paidAt: '2026-01-03T00:00:00.000Z' }

    saveLocalSettlement(first, storage)
    saveLocalSettlement(replacement, storage)
    saveLocalSettlement(nextOrder, storage)

    assert.deepEqual(getLocalSettlement('1', '10', storage), replacement)
    assert.deepEqual(getLatestTableSettlement('1', storage), nextOrder)
})