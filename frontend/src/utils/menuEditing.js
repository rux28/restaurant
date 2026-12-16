export const EMPTY_MENU_FORM = {
    name: '',
    description: '',
    price: '',
    category: 'MAIN',
    dietaryTags: [],
    imageUrl: '',
    available: true,
}

export function hasManagerAccess(profile) {
    return profile?.role === 'MANAGER'
}

export function isMenuFormDirty(form, editingId, items) {
    const item = editingId ? items.find((row) => row.id === editingId) : null
    if (editingId && !item) return true

    const initialForm = item
        ? {
              name: item.name,
              description: item.description ?? '',
              price: String(item.price),
              category: item.category,
              dietaryTags: item.dietaryTags ?? [],
              imageUrl: item.imageUrl ?? '',
              available: item.available,
          }
        : EMPTY_MENU_FORM

    return Object.keys(EMPTY_MENU_FORM).some((key) => {
        if (key === 'dietaryTags') {
            const selectedTags = [...(form.dietaryTags ?? [])].sort()
            const originalTags = [...(initialForm.dietaryTags ?? [])].sort()
            return JSON.stringify(selectedTags) !== JSON.stringify(originalTags)
        }
        return form[key] !== initialForm[key]
    })
}

export function canLeaveMenuEditor({ isBusy, isDirty, confirmDiscard }) {
    if (isBusy) return false
    if (!isDirty) return true
    return typeof confirmDiscard === 'function' && confirmDiscard()
}