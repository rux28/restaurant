import assert from 'node:assert/strict'
import test from 'node:test'
import {
    calculatePercentage,
    calculateAverageBillCents,
    calculateTipRate,
    formatReportDate,
    parseReportDate,
    validateEarningsTipsDateRange,
} from './report.js'

test('requires both report dates', () => {
    assert.equal(validateEarningsTipsDateRange('', ''), 'Choose both a start date and an end date.')
})

test('parses and formats report dates as day, month, year', () => {
    assert.equal(parseReportDate('31/03/2027'), '2027-03-31')
    assert.equal(formatReportDate('2027-03-31'), '31/03/2027')
    assert.equal(parseReportDate('31/02/2027'), null)
    assert.equal(parseReportDate('2027-03-31'), null)
})

test('rejects reversed dates and starts before the minimum date', () => {
    assert.equal(validateEarningsTipsDateRange('02/12/2026', '01/12/2026'), 'Start date must be on or before end date.')
    assert.equal(validateEarningsTipsDateRange('30/11/2026', '01/12/2026'), 'Start date cannot be before 01/12/2026.')
})

test('accepts the minimum date as an inclusive single-day range', () => {
    assert.equal(validateEarningsTipsDateRange('01/12/2026', '01/12/2026'), null)
})

test('calculates report shares and safely handles zero totals', () => {
    assert.equal(calculatePercentage(25, 100), 25)
    assert.equal(calculatePercentage(1, 3), 33.3)
    assert.equal(calculatePercentage(0, 0), 0)
    assert.equal(calculatePercentage(100, 0), 0)
})

test('calculates average bill per settlement and returns no value without settlements', () => {
    assert.equal(calculateAverageBillCents(10_000, 4), 2_500)
    assert.equal(calculateAverageBillCents(10_001, 2), 5_001)
    assert.equal(calculateAverageBillCents(0, 0), null)
})

test('calculates tip rate from tipped settlements and returns no value without settlements', () => {
    assert.equal(calculateTipRate(2, 3), 66.7)
    assert.equal(calculateTipRate(0, 3), 0)
    assert.equal(calculateTipRate(0, 0), null)
})