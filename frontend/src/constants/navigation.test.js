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

test('includes manager destinations alongside floor operations', () => {
    assert.deepEqual(paths({ role: 'MANAGER' }), [
        '/',
        '/menu',
        '/waiter/tables',
        '/waiter/reservations',
        '/manager/menu',
        '/manager/tables',
        '/manager/staff',
    ])
})