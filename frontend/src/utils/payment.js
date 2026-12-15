export const PAYMENT_METHOD_LABELS = {
    CASH: 'Cash',
    CARD: 'Card (debit / credit)',
    VOUCHER: 'Meal tickets / vouchers',
}

export const MAX_PAYMENT_ROWS = 50
const PENDING_SETTLEMENTS_KEY = 'restaurant.pendingSettlements'

function parseAmountCents(value, { blankIsZero = false } = {}) {
    if (typeof value === 'string' && value.trim() === '') return blankIsZero ? 0 : null
    if (typeof value !== 'number' && typeof value !== 'string') return null

    const text = String(value).trim()
    if (!/^(?:\d+(?:\.\d{0,2})?|\.\d{1,2})$/.test(text)) return null

    const [whole, fraction = ''] = text.split('.')
    const cents = Number(whole || 0) * 100 + Number(fraction.padEnd(2, '0') || 0)
    return Number.isSafeInteger(cents) ? cents : null
}

export function calculatePaymentSummary(billAmount, payments, manualTipAmount = '') {
    const billCents = parseAmountCents(billAmount)
    const paymentCents = payments.map(({ amount }) => parseAmountCents(amount))
    const manualTipCents = parseAmountCents(manualTipAmount, { blankIsZero: true })
    const totalPaidCents = paymentCents.reduce((total, cents) => total + (cents ?? 0), 0)
    const automaticTipCents = billCents === null ? 0 : Math.max(0, totalPaidCents - billCents)
    const totalTipCents = automaticTipCents + (manualTipCents ?? 0)
    const amountsValid = paymentCents.every((cents) => cents !== null && cents > 0)
        && manualTipCents !== null
        && Number.isSafeInteger(totalPaidCents)
        && Number.isSafeInteger(totalTipCents)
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

export function createSettlementRequest({ orderId, payments, summary }) {
    const numericOrderId = Number(orderId)
    if (!Number.isSafeInteger(numericOrderId) || numericOrderId <= 0) {
        throw new Error('A valid order is required to record a settlement.')
    }
    if (!summary?.canFinalize
        || !Array.isArray(payments)
        || payments.length === 0
        || payments.length > MAX_PAYMENT_ROWS
        || payments.length !== summary.paymentCents.length) {
        throw new Error('The bill must be fully paid before it can be settled.')
    }

    return {
        orderId: numericOrderId,
        expectedBillCents: summary.billCents,
        payments: payments.map(({ method }, index) => ({
            method,
            amountCents: summary.paymentCents[index],
        })),
        manualTipCents: summary.manualTipCents ?? 0,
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

function readPendingSettlements(storage) {
    const target = getStorage(storage)
    if (!target) return []

    try {
        const parsed = JSON.parse(target.getItem(PENDING_SETTLEMENTS_KEY) ?? '[]')
        return Array.isArray(parsed) ? parsed : []
    } catch {
        return []
    }
}

export function getPendingSettlementRequest(tableId, storage) {
    if (tableId == null) return null
    return readPendingSettlements(storage).find(
        (entry) => entry && typeof entry === 'object' && String(entry.tableId) === String(tableId)
                && entry.request && typeof entry.request === 'object',
    ) ?? null
}

export function savePendingSettlementRequest(tableId, request, storage) {
    const target = getStorage(storage)
    if (!target) throw new Error('Session storage is unavailable; the retry request could not be saved.')
    if (tableId == null || request?.orderId == null) throw new Error('A table and order are required to save a retry request.')

    const entry = { tableId: String(tableId), orderId: String(request.orderId), request }
    const entries = readPendingSettlements(target).filter(
        (saved) => !saved || String(saved.tableId) !== String(tableId),
    )
    entries.push(entry)
    target.setItem(PENDING_SETTLEMENTS_KEY, JSON.stringify(entries))
    return entry
}

export function clearPendingSettlementRequest(tableId, orderId, storage) {
    const target = getStorage(storage)
    if (!target || tableId == null || orderId == null) return

    const entries = readPendingSettlements(target).filter(
        (saved) => !saved || !(String(saved.tableId) === String(tableId) && String(saved.orderId) === String(orderId)),
    )
    target.setItem(PENDING_SETTLEMENTS_KEY, JSON.stringify(entries))
}