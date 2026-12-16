import assert from 'node:assert/strict'
import test from 'node:test'
import { canLeaveMenuEditor, EMPTY_MENU_FORM, hasManagerAccess, isMenuFormDirty } from './menuEditing.js'

test('only managers can enter menu editing mode', () => {
    assert.equal(hasManagerAccess({ role: 'MANAGER' }), true)
    assert.equal(hasManagerAccess({ role: 'WAITER' }), false)
    assert.equal(hasManagerAccess(null), false)
})

test('detects changes to new and existing menu forms', () => {
    assert.equal(isMenuFormDirty(EMPTY_MENU_FORM, null, []), false)
    assert.equal(isMenuFormDirty({ ...EMPTY_MENU_FORM, name: 'Soup' }, null, []), true)

    const item = {
        id: 1,
        name: 'Soup',
        description: null,
        price: 12,
        category: 'MAIN',
        dietaryTags: ['VEGAN', 'SPICY'],
        imageUrl: null,
        available: true,
    }
    const unchangedForm = {
        ...EMPTY_MENU_FORM,
        name: 'Soup',
        price: '12',
        dietaryTags: ['SPICY', 'VEGAN'],
    }
    assert.equal(isMenuFormDirty(unchangedForm, 1, [item]), false)
    assert.equal(isMenuFormDirty({ ...unchangedForm, price: '13' }, 1, [item]), true)
    assert.equal(isMenuFormDirty(EMPTY_MENU_FORM, 99, []), true)
})

test('blocks leaving during a mutation and confirms before discarding edits', () => {
    let confirmed = false
    assert.equal(canLeaveMenuEditor({ isBusy: true, isDirty: false }), false)
    assert.equal(canLeaveMenuEditor({ isBusy: false, isDirty: false }), true)
    assert.equal(
        canLeaveMenuEditor({
            isBusy: false,
            isDirty: true,
            confirmDiscard: () => {
                confirmed = true
                return false
            },
        }),
        false,
    )
    assert.equal(confirmed, true)
    assert.equal(canLeaveMenuEditor({ isBusy: false, isDirty: true, confirmDiscard: () => true }), true)
})