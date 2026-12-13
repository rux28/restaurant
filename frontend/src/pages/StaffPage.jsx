import { useEffect, useMemo, useState } from 'react'
import { Alert, Badge, Button, Card, Col, Container, Form, Row, Spinner, Table } from 'react-bootstrap'
import { useAuth } from '../auth/useAuth'
import { apiErrorMessage } from '../api/client'
import { changeStaffRole, changeStaffStatus, createStaff, getStaff } from '../api/staff'
import AppNavbar from '../components/AppNavbar'
import { ROLE_LABELS, STAFF_ROLES } from '../constants/roles'

const EMPTY_FORM = { email: '', name: '', role: 'WAITER' }

/*
 * UC-7 Manage staff accounts (issue #14).
 * A new staff member is only a USERS row with an email and a role. They become "linked"
 * the first time they sign in with that (verified) email, by Google or email/password.
 */
export default function StaffPage() {
    const { profile } = useAuth()

    const [staff, setStaff] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [notice, setNotice] = useState(null)
    const [busyId, setBusyId] = useState(null) // row currently being saved
    const [search, setSearch] = useState('')

    const [form, setForm] = useState(EMPTY_FORM)
    const [formErrors, setFormErrors] = useState({})
    const [creating, setCreating] = useState(false)

    // Load the list once; `ignore` stops a late response from updating an unmounted page
    useEffect(() => {
        let ignore = false
        getStaff()
            .then((data) => !ignore && setStaff(data))
            .catch((err) => !ignore && setError(apiErrorMessage(err)))
            .finally(() => !ignore && setLoading(false))
        return () => {
            ignore = true
        }
    }, [])

    const replaceRow = (updated) => setStaff((rows) => rows.map((row) => (row.id === updated.id ? updated : row)))

    const runRowAction = async (id, action, successMessage) => {
        setBusyId(id)
        setError(null)
        setNotice(null)
        try {
            const updated = await action()
            replaceRow(updated)
            setNotice(successMessage(updated))
        } catch (err) {
            setError(apiErrorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    const handleRoleChange = (member, role) =>
        runRowAction(
            member.id,
            () => changeStaffRole(member.id, role),
            (updated) => `${displayName(updated)} is now ${ROLE_LABELS[updated.role] ?? updated.role}.`,
        )

    const handleStatusToggle = (member) => {
        const nextStatus = member.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
        return runRowAction(
            member.id,
            () => changeStaffStatus(member.id, nextStatus),
            (updated) =>
                updated.status === 'DISABLED'
                    ? `${displayName(updated)} was disabled and can no longer sign in.`
                    : `${displayName(updated)} was re-enabled.`,
        )
    }

    const handleCreate = async (event) => {
        event.preventDefault()
        setCreating(true)
        setFormErrors({})
        setError(null)
        setNotice(null)
        try {
            const created = await createStaff({
                email: form.email.trim(),
                name: form.name.trim() || null,
                role: form.role,
            })
            setStaff((rows) => [...rows, created])
            setForm(EMPTY_FORM)
            setNotice(`${created.email} was added. They can sign in with this email once they verify it.`)
        } catch (err) {
            const data = err.response?.data
            // Bean Validation errors come back as { field: message }
            if (err.response?.status === 400 && data && !data.errorMessage) {
                setFormErrors(data)
            } else {
                setError(apiErrorMessage(err))
            }
        } finally {
            setCreating(false)
        }
    }

    const visibleStaff = useMemo(() => {
        const query = search.trim().toLowerCase()
        const sorted = [...staff].sort((a, b) => displayName(a).localeCompare(displayName(b)))
        if (!query) return sorted
        return sorted.filter(
            (member) =>
                member.email.toLowerCase().includes(query) || (member.name ?? '').toLowerCase().includes(query),
        )
    }, [staff, search])

    return (
        <>
            <AppNavbar />

            <Container className="py-4">
                <h1 className="h3 mb-1">Staff</h1>
                <p className="text-muted mb-4">Add staff accounts, change roles and disable access.</p>

                {error && (
                    <Alert variant="danger" dismissible onClose={() => setError(null)}>
                        {error}
                    </Alert>
                )}
                {notice && (
                    <Alert variant="success" dismissible onClose={() => setNotice(null)}>
                        {notice}
                    </Alert>
                )}

                <Card className="mb-4">
                    <Card.Body>
                        <Card.Title className="h5">Add staff member</Card.Title>
                        <Form onSubmit={handleCreate} noValidate>
                            <Row className="g-3 align-items-start">
                                <Col md={4}>
                                    <Form.Group controlId="staff-email">
                                        <Form.Label>Email</Form.Label>
                                        <Form.Control
                                            type="email"
                                            value={form.email}
                                            onChange={(e) => setForm({ ...form, email: e.target.value })}
                                            isInvalid={Boolean(formErrors.email)}
                                            placeholder="name@example.com"
                                            required
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.email}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={3}>
                                    <Form.Group controlId="staff-name">
                                        <Form.Label>Name (optional)</Form.Label>
                                        <Form.Control
                                            value={form.name}
                                            onChange={(e) => setForm({ ...form, name: e.target.value })}
                                        />
                                    </Form.Group>
                                </Col>
                                <Col md={3}>
                                    <Form.Group controlId="staff-role">
                                        <Form.Label>Role</Form.Label>
                                        <Form.Select
                                            value={form.role}
                                            onChange={(e) => setForm({ ...form, role: e.target.value })}
                                            isInvalid={Boolean(formErrors.role)}
                                        >
                                            {STAFF_ROLES.map((role) => (
                                                <option key={role} value={role}>
                                                    {ROLE_LABELS[role] ?? role}
                                                </option>
                                            ))}
                                        </Form.Select>
                                        <Form.Control.Feedback type="invalid">{formErrors.role}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={2} className="d-grid">
                                    <Form.Label className="d-none d-md-block">&nbsp;</Form.Label>
                                    <Button type="submit" disabled={creating || !form.email.trim()}>
                                        {creating && <Spinner size="sm" animation="border" className="me-2" />}
                                        Add
                                    </Button>
                                </Col>
                            </Row>
                        </Form>
                    </Card.Body>
                </Card>

                <Card>
                    <Card.Body>
                        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                            <Card.Title className="h5 mb-0">
                                All staff {!loading && <span className="text-muted">({staff.length})</span>}
                            </Card.Title>
                            <Form.Control
                                type="search"
                                placeholder="Search by name or email"
                                value={search}
                                onChange={(e) => setSearch(e.target.value)}
                                style={{ maxWidth: 280 }}
                                aria-label="Search staff"
                            />
                        </div>

                        {loading ? (
                            <div className="d-flex justify-content-center py-4">
                                <Spinner animation="border" role="status" />
                            </div>
                        ) : visibleStaff.length === 0 ? (
                            <p className="text-muted mb-0">
                                {staff.length === 0 ? 'No staff accounts yet.' : 'No staff match your search.'}
                            </p>
                        ) : (
                            <Table responsive hover className="align-middle mb-0">
                                <thead>
                                <tr>
                                    <th>Name</th>
                                    <th>Email</th>
                                    <th style={{ width: 160 }}>Role</th>
                                    <th>Status</th>
                                    <th className="text-end">Actions</th>
                                </tr>
                                </thead>
                                <tbody>
                                {visibleStaff.map((member) => {
                                    const isSelf = member.id === profile.id
                                    const busy = busyId === member.id
                                    return (
                                        <tr key={member.id} className={member.status === 'DISABLED' ? 'text-muted' : ''}>
                                            <td>
                                                {member.name ?? <span className="text-muted">—</span>}
                                                {isSelf && (
                                                    <Badge bg="light" text="dark" className="ms-2">
                                                        You
                                                    </Badge>
                                                )}
                                            </td>
                                            <td>{member.email}</td>
                                            <td>
                                                <Form.Select
                                                    size="sm"
                                                    value={member.role}
                                                    onChange={(e) => handleRoleChange(member, e.target.value)}
                                                    disabled={isSelf || busy}
                                                    aria-label={`Role for ${member.email}`}
                                                    title={isSelf ? 'You cannot change your own role' : undefined}
                                                >
                                                    {STAFF_ROLES.map((role) => (
                                                        <option key={role} value={role}>
                                                            {ROLE_LABELS[role] ?? role}
                                                        </option>
                                                    ))}
                                                </Form.Select>
                                            </td>
                                            <td>
                                                <StatusBadges member={member} />
                                            </td>
                                            <td className="text-end">
                                                <Button
                                                    size="sm"
                                                    variant="outline-dark"
                                                    onClick={() => handleStatusToggle(member)}
                                                    disabled={isSelf || busy}
                                                    title={isSelf ? 'You cannot disable your own account' : undefined}
                                                >
                                                    {busy && <Spinner size="sm" animation="border" className="me-1" />}
                                                    {member.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                                                </Button>
                                            </td>
                                        </tr>
                                    )
                                })}
                                </tbody>
                            </Table>
                        )}
                    </Card.Body>
                </Card>
            </Container>
        </>
    )
}

function StatusBadges({ member }) {
    return (
        <div className="d-flex flex-wrap gap-1">
            {member.status === 'ACTIVE' ? (
                <Badge bg="success">Active</Badge>
            ) : (
                <Badge bg="secondary">Disabled</Badge>
            )}
            {!member.linked && (
                <Badge bg="primary" text="dark" title="Has not signed in yet">
                    Invite pending
                </Badge>
            )}
        </div>
    )
}

function displayName(member) {
    return member.name ?? member.email
}