export function getNavigationLinks(profile) {
    const links = []

    if (profile) links.push({ label: 'Home', to: '/' })
    links.push({ label: 'Menu', to: '/menu' })

    if (profile && profile.role === 'MANAGER') {
        links.push(
            { label: 'Floor plan', to: '/waiter/tables' },
            { label: 'Bookings', to: '/waiter/reservations' },
            { label: 'Edit menu', to: '/manager/menu' },
            { label: 'Tables', to: '/manager/tables' },
            { label: 'Staff', to: '/manager/staff' },
            { label: 'Manager dashboard', to: '/manager' },
        )
    } else if (profile && profile.role === 'WAITER') {
        links.push(
            { label: 'Floor plan', to: '/waiter/tables' },
            { label: 'Bookings', to: '/waiter/reservations' },
        )
    } else if (profile) {
        links.push({ label: 'Reservations', to: '/reservations' })
    }

    return links
}