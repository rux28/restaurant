export const PAYMENT_METHOD_LABELS = {
    CASH: 'Cash',
    CARD: 'Card (debit / credit)',
    VOUCHER: 'Meal tickets / vouchers',
}

const STORAGE_KEY = 'restaurant.localSettlements'

function parseAmountCents(value, { blankIsZero = false } = {}) {
    if (typeof value === 'string' && value.trim() === '') return blankIsZero ? 0 : null
    if (typeof value !== 'number' && typeof value !== 'string') return null

    const amount = Number(value)
    if (!Number.isFinite(amount) || amount < 0) return null

    const cents = Math.round((amount + Number.EPSILON) * 100)
    return Number.isSafeInteger(cents) ? cents : null
}

export function calculatePaymentSummary(billAmount, payments, manualTipAmount = '') {
    const billCents = parseAmountCents(billAmount)
    const paymentCents = payments.map(({ amount }) => parseAmountCents(amount))
    const manualTipCents = parseAmountCents(manualTipAmount, { blankIsZero: true })
    const totalPaidCents = paymentCents.reduce((total, cents) => total + (cents ?? 0), 0)
    const amountsValid = paymentCents.every((cents) => cents !== null && cents > 0) && manualTipCents !== null
    const automaticTipCents = billCents === null ? 0 : Math.max(0, totalPaidCents - billCents)
    const totalTipCents = automaticTipCents + (manualTipCents ?? 0)
    const tipPercent = billCents ? (totalTipCents / billCents) * 100 : 0

    return {
        billCents,
        paymentCents,
        totalPaidCents,
        automaticTipCents,
        manualTipCents,
        totalTipCents,
        tipPercent,
        amountsValid,
        underpaid: billCents !== null && totalPaidCents < billCents,
        canFinalize: billCents !== null && billCents > 0 && payments.length > 0 && amountsValid && totalPaidCents >= billCents,
    }
}

export function createSettlementRecord({ tableId, orderId, payments, summary, paidAt = new Date().toISOString() }) {
    if (tableId == null || orderId == null) throw new Error('A table and order are required to record a settlement.')
    if (!summary.canFinalize) throw new Error('The bill must be fully paid before it can be settled.')

    return {
        tableId: String(tableId),
        orderId: String(orderId),
        payments: payments.map(({ method }, index) => ({ method, amountCents: summary.paymentCents[index] })),
        billCents: summary.billCents,
        totalPaidCents: summary.totalPaidCents,
        automaticTipCents: summary.automaticTipCents,
        manualTipCents: summary.manualTipCents,
        totalTipCents: summary.totalTipCents,
        tipPercent: summary.tipPercent,
        paidAt,
    }
}

function getStorage(storage) {
    if (storage != null) return storage

    try {
        return globalThis.sessionStorage
    } catch {
        return null
    }
}

function readSettlements(storage) {
    const target = getStorage(storage)
    if (!target) return []

    try {
        const parsed = JSON.parse(target.getItem(STORAGE_KEY) ?? '[]')
        return Array.isArray(parsed) ? parsed : []
    } catch {
        return []
    }
}

export function getLocalSettlement(tableId, orderId, storage) {
    if (tableId == null || orderId == null) return null
    return readSettlements(storage).find(
        (record) => String(record.tableId) === String(tableId) && String(record.orderId) === String(orderId),
    ) ?? null
}

export function getLatestTableSettlement(tableId, storage) {
    if (tableId == null) return null
    return (
        readSettlements(storage)
            .filter((record) => String(record.tableId) === String(tableId))
            .sort((a, b) => new Date(b.paidAt).getTime() - new Date(a.paidAt).getTime())[0] ?? null
    )
}

export function saveLocalSettlement(record, storage) {
    const target = getStorage(storage)
    if (!target) throw new Error('Session storage is unavailable; the settlement was not saved.')

    const settlements = readSettlements(target).filter(
        (saved) => !(String(saved.tableId) === String(record.tableId) && String(saved.orderId) === String(record.orderId)),
    )
    settlements.push(record)
    target.setItem(STORAGE_KEY, JSON.stringify(settlements))
    return record
}