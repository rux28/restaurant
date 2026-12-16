export const MIN_REPORT_START_DATE = '2026-12-01'

function isValidIsoDate(value) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false
    const date = new Date(`${value}T00:00:00.000Z`)
    return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value
}

export function parseReportDate(value) {
    const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value)
    if (!match) return null
    const isoDate = `${match[3]}-${match[2]}-${match[1]}`
    return isValidIsoDate(isoDate) ? isoDate : null
}

export function formatReportDate(isoDate) {
    if (!isValidIsoDate(isoDate)) return ''
    return `${isoDate.slice(8, 10)}/${isoDate.slice(5, 7)}/${isoDate.slice(0, 4)}`
}

export function validateEarningsTipsDateRange(startDate, endDate) {
    if (!startDate || !endDate) return 'Choose both a start date and an end date.'
    const startIsoDate = parseReportDate(startDate)
    const endIsoDate = parseReportDate(endDate)
    if (!startIsoDate || !endIsoDate) return 'Enter valid dates in DD/MM/YYYY format.'
    if (startIsoDate < MIN_REPORT_START_DATE) return 'Start date cannot be before 01/12/2026.'
    if (startIsoDate > endIsoDate) return 'Start date must be on or before end date.'
    return null
}

export function calculatePercentage(amount, total) {
    if (!Number.isFinite(amount) || !Number.isFinite(total) || amount <= 0 || total <= 0) return 0
    return Math.round((amount / total) * 1000) / 10
}

export function calculateAverageBillCents(totalSalesCents, settlementCount) {
    if (!Number.isFinite(totalSalesCents) || totalSalesCents < 0
        || !Number.isFinite(settlementCount) || settlementCount <= 0) return null
    return Math.round(totalSalesCents / settlementCount)
}

export function calculateTipRate(tippedSettlementCount, settlementCount) {
    if (!Number.isFinite(tippedSettlementCount) || tippedSettlementCount < 0
        || !Number.isFinite(settlementCount) || settlementCount <= 0) return null
    return calculatePercentage(tippedSettlementCount, settlementCount)
}