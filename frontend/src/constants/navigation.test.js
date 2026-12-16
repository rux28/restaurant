import assert from 'node:assert/strict'
import test from 'node:test'
import { getNavigationLinks } from './navigation.js'

const paths = (profile) => getNavigationLinks(profile).map(({ to }) => to)

test('shows public and client navigation to signed-out visitors and clients', () => {
    assert.deepEqual(paths(null), ['/menu'])
    assert.deepEqual(paths({ role: 'CLIENT' }), ['/', '/menu', '/reservations'])
})

test('shows floor operations to waiters', () => {
    assert.deepEqual(paths({ role: 'WAITER' }), ['/', '/menu', '/waiter/tables', '/waiter/reservations'])
})

test('includes manager destinations alongside a single shared menu link', () => {
    assert.deepEqual(paths({ role: 'MANAGER' }), [
        '/',
        '/menu',
        '/waiter/tables',
        '/waiter/reservations',
        '/manager/tables',
        '/manager/staff',
        '/manager',
    ])
    assert.equal(paths({ role: 'MANAGER' }).filter((path) => path === '/menu').length, 1)
})

test('labels the manager dashboard distinctly from the report destination', () => {
    const managerLinks = getNavigationLinks({ role: 'MANAGER' })
    assert.equal(managerLinks.find(({ to }) => to === '/manager')?.label, 'Manager dashboard')
    assert.equal(managerLinks.some(({ to }) => to === '/manager/reports/earnings-tips'), false)
})