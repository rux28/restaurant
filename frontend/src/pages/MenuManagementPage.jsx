import { useEffect, useMemo, useState } from 'react'
import { Alert, Badge, Button, Card, Col, Container, Form, Modal, Row, Spinner, Table } from 'react-bootstrap'
import { apiErrorMessage } from '../api/client'
import {
    changeMenuItemAvailability,
    createMenuItem,
    deleteMenuItem,
    getMenuItems,
    updateMenuItem,
} from '../api/menu'
import AppNavbar from '../components/AppNavbar'
import { CATEGORY_LABELS, DIETARY_TAG_LABELS, DIETARY_TAGS, formatPrice, MENU_CATEGORIES } from '../constants/menu'
import { isMenuFormDirty, EMPTY_MENU_FORM } from '../utils/menuEditing'

/*
 * Menu management (manager). Items marked unavailable stay here but are hidden from clients
 * and can't be ordered. Deleting archives the item on the backend, so past orders keep it.
 */
export default function MenuManagementPage({ embedded = false, onEditorStateChange }) {
    const [items, setItems] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [notice, setNotice] = useState(null)
    const [busyId, setBusyId] = useState(null) // row currently being saved
    const [search, setSearch] = useState('')
    const [categoryFilter, setCategoryFilter] = useState('ALL')

    const [form, setForm] = useState(EMPTY_MENU_FORM)
    const [editingId, setEditingId] = useState(null) // null = adding a new item
    const [formErrors, setFormErrors] = useState({})
    const [saving, setSaving] = useState(false)

    const [toDelete, setToDelete] = useState(null)

    const hasUnsavedChanges = isMenuFormDirty(form, editingId, items)
    const isBusy = saving || busyId !== null

    useEffect(() => {
        onEditorStateChange?.({ isDirty: hasUnsavedChanges, isBusy })
    }, [hasUnsavedChanges, isBusy, onEditorStateChange])

    useEffect(() => {
        let ignore = false
        getMenuItems()
            .then((data) => !ignore && setItems(data))
            .catch((err) => !ignore && setError(apiErrorMessage(err)))
            .finally(() => !ignore && setLoading(false))
        return () => {
            ignore = true
        }
    }, [])

    const clearMessages = () => {
        setError(null)
        setNotice(null)
    }

    const resetForm = () => {
        setForm(EMPTY_MENU_FORM)
        setEditingId(null)
        setFormErrors({})
    }

    const startEdit = (item) => {
        clearMessages()
        setFormErrors({})
        setEditingId(item.id)
        setForm({
            name: item.name,
            description: item.description ?? '',
            price: String(item.price),
            category: item.category,
            dietaryTags: item.dietaryTags ?? [],
            imageUrl: item.imageUrl ?? '',
            available: item.available,
        })
        window.scrollTo({ top: 0, behavior: 'smooth' })
    }

    const toggleTag = (tag) =>
        setForm((current) => ({
            ...current,
            dietaryTags: current.dietaryTags.includes(tag)
                ? current.dietaryTags.filter((t) => t !== tag)
                : [...current.dietaryTags, tag],
        }))

    const handleSubmit = async (event) => {
        event.preventDefault()
        setSaving(true)
        setFormErrors({})
        clearMessages()
        const payload = {
            name: form.name.trim(),
            description: form.description.trim() || null,
            price: form.price === '' ? null : Number(form.price),
            category: form.category,
            dietaryTags: form.dietaryTags,
            imageUrl: form.imageUrl.trim() || null,
            available: form.available,
        }
        try {
            if (editingId) {
                const updated = await updateMenuItem(editingId, payload)
                setItems((rows) => rows.map((row) => (row.id === updated.id ? updated : row)))
                setNotice(`${updated.name} was updated.`)
            } else {
                const created = await createMenuItem(payload)
                setItems((rows) => [...rows, created])
                setNotice(`${created.name} was added to the menu.`)
            }
            resetForm()
        } catch (err) {
            const data = err.response?.data
            // Bean Validation errors come back as { field: message }
            if (err.response?.status === 400 && data && !data.errorMessage) {
                setFormErrors(data)
            } else {
                setError(apiErrorMessage(err))
            }
        } finally {
            setSaving(false)
        }
    }

    const handleAvailabilityToggle = async (item) => {
        setBusyId(item.id)
        clearMessages()
        try {
            const updated = await changeMenuItemAvailability(item.id, !item.available)
            setItems((rows) => rows.map((row) => (row.id === updated.id ? updated : row)))
            setNotice(
                updated.available
                    ? `${updated.name} is available again.`
                    : `${updated.name} is now unavailable and hidden from clients.`,
            )
        } catch (err) {
            setError(apiErrorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    const handleDelete = async () => {
        const item = toDelete
        setToDelete(null)
        setBusyId(item.id)
        clearMessages()
        try {
            await deleteMenuItem(item.id)
            setItems((rows) => rows.filter((row) => row.id !== item.id))
            if (editingId === item.id) resetForm()
            setNotice(`${item.name} was removed from the menu.`)
        } catch (err) {
            setError(apiErrorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    // [[category, items[]], ...] in menu order, after search and category filter
    const groupedItems = useMemo(() => {
        const query = search.trim().toLowerCase()
        return MENU_CATEGORIES.filter((category) => categoryFilter === 'ALL' || categoryFilter === category)
            .map((category) => [
                category,
                items
                    .filter((item) => item.category === category)
                    .filter(
                        (item) =>
                            !query ||
                            item.name.toLowerCase().includes(query) ||
                            (item.description ?? '').toLowerCase().includes(query),
                    )
                    .sort((a, b) => a.name.localeCompare(b.name)),
            ])
            .filter(([, categoryItems]) => categoryItems.length > 0)
    }, [items, search, categoryFilter])

    const ContentContainer = embedded ? 'div' : Container

    return (
        <>
            {!embedded && <AppNavbar />}

            <ContentContainer className={embedded ? '' : 'py-4'}>
                {!embedded && (
                    <>
                        <h1 className="h3 mb-1">Menu</h1>
                        <p className="text-muted mb-4">Add dishes, change prices and mark items as unavailable.</p>
                    </>
                )}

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
                        <Card.Title className="h5">{editingId ? `Edit ${form.name || 'item'}` : 'Add menu item'}</Card.Title>
                        <Form onSubmit={handleSubmit} noValidate>
                            <Row className="g-3">
                                <Col md={5}>
                                    <Form.Group controlId="menu-name">
                                        <Form.Label>Name</Form.Label>
                                        <Form.Control
                                            value={form.name}
                                            onChange={(e) => setForm({ ...form, name: e.target.value })}
                                            isInvalid={Boolean(formErrors.name)}
                                            maxLength={100}
                                            required
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.name}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={4}>
                                    <Form.Group controlId="menu-category">
                                        <Form.Label>Category</Form.Label>
                                        <Form.Select
                                            value={form.category}
                                            onChange={(e) => setForm({ ...form, category: e.target.value })}
                                            isInvalid={Boolean(formErrors.category)}
                                        >
                                            {MENU_CATEGORIES.map((category) => (
                                                <option key={category} value={category}>
                                                    {CATEGORY_LABELS[category]}
                                                </option>
                                            ))}
                                        </Form.Select>
                                        <Form.Control.Feedback type="invalid">{formErrors.category}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={3}>
                                    <Form.Group controlId="menu-price">
                                        <Form.Label>Price (lei)</Form.Label>
                                        <Form.Control
                                            type="number"
                                            min="0.01"
                                            step="0.01"
                                            value={form.price}
                                            onChange={(e) => setForm({ ...form, price: e.target.value })}
                                            isInvalid={Boolean(formErrors.price)}
                                            required
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.price}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={12}>
                                    <Form.Group controlId="menu-description">
                                        <Form.Label>Description (optional)</Form.Label>
                                        <Form.Control
                                            as="textarea"
                                            rows={2}
                                            value={form.description}
                                            onChange={(e) => setForm({ ...form, description: e.target.value })}
                                            isInvalid={Boolean(formErrors.description)}
                                            maxLength={500}
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.description}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col md={7}>
                                    <Form.Label className="d-block">Dietary tags</Form.Label>
                                    {DIETARY_TAGS.map((tag) => (
                                        <Form.Check
                                            key={tag}
                                            inline
                                            type="checkbox"
                                            id={`menu-tag-${tag}`}
                                            label={DIETARY_TAG_LABELS[tag]}
                                            checked={form.dietaryTags.includes(tag)}
                                            onChange={() => toggleTag(tag)}
                                        />
                                    ))}
                                </Col>
                                <Col md={5}>
                                    <Form.Group controlId="menu-image">
                                        <Form.Label>Image URL (optional)</Form.Label>
                                        <Form.Control
                                            type="url"
                                            value={form.imageUrl}
                                            onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
                                            isInvalid={Boolean(formErrors.imageUrl)}
                                            placeholder="https://..."
                                        />
                                        <Form.Control.Feedback type="invalid">{formErrors.imageUrl}</Form.Control.Feedback>
                                    </Form.Group>
                                </Col>
                                <Col xs={12} className="d-flex flex-wrap align-items-center gap-3">
                                    <Form.Check
                                        type="switch"
                                        id="menu-available"
                                        label="Available to order"
                                        checked={form.available}
                                        onChange={(e) => setForm({ ...form, available: e.target.checked })}
                                    />
                                    <div className="ms-auto d-flex gap-2">
                                        {editingId && (
                                            <Button variant="outline-secondary" onClick={resetForm} disabled={saving}>
                                                Cancel
                                            </Button>
                                        )}
                                        <Button type="submit" disabled={saving || !form.name.trim() || form.price === ''}>
                                            {saving && <Spinner size="sm" animation="border" className="me-2" />}
                                            {editingId ? 'Save changes' : 'Add item'}
                                        </Button>
                                    </div>
                                </Col>
                            </Row>
                        </Form>
                    </Card.Body>
                </Card>

                <Card>
                    <Card.Body>
                        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                            <Card.Title className="h5 mb-0">
                                All items {!loading && <span className="text-muted">({items.length})</span>}
                            </Card.Title>
                            <div className="d-flex flex-wrap gap-2">
                                <Form.Select
                                    value={categoryFilter}
                                    onChange={(e) => setCategoryFilter(e.target.value)}
                                    style={{ maxWidth: 200 }}
                                    aria-label="Filter by category"
                                >
                                    <option value="ALL">All categories</option>
                                    {MENU_CATEGORIES.map((category) => (
                                        <option key={category} value={category}>
                                            {CATEGORY_LABELS[category]}
                                        </option>
                                    ))}
                                </Form.Select>
                                <Form.Control
                                    type="search"
                                    placeholder="Search by name or description"
                                    value={search}
                                    onChange={(e) => setSearch(e.target.value)}
                                    style={{ maxWidth: 280 }}
                                    aria-label="Search menu items"
                                />
                            </div>
                        </div>

                        {loading ? (
                            <div className="d-flex justify-content-center py-4">
                                <Spinner animation="border" role="status" />
                            </div>
                        ) : groupedItems.length === 0 ? (
                            <p className="text-muted mb-0">
                                {items.length === 0 ? 'The menu is empty. Add the first item above.' : 'No items found.'}
                            </p>
                        ) : (
                            groupedItems.map(([category, categoryItems]) => (
                                <section key={category} className="mb-4">
                                    <h2 className="h6 text-uppercase text-muted mb-2">
                                        {CATEGORY_LABELS[category]} ({categoryItems.length})
                                    </h2>
                                    <Table responsive hover className="align-middle mb-0">
                                        <thead>
                                        <tr>
                                            <th>Item</th>
                                            <th>Tags</th>
                                            <th className="text-end" style={{ width: 120 }}>Price</th>
                                            <th style={{ width: 140 }}>Available</th>
                                            <th className="text-end" style={{ width: 170 }}>Actions</th>
                                        </tr>
                                        </thead>
                                        <tbody>
                                        {categoryItems.map((item) => {
                                            const busy = busyId === item.id
                                            return (
                                                <tr
                                                    key={item.id}
                                                    className={item.available ? '' : 'text-muted'}
                                                    style={editingId === item.id ? { outline: '2px solid var(--bs-primary)' } : undefined}
                                                >
                                                    <td>
                                                        <div className="fw-semibold">{item.name}</div>
                                                        {item.description && <div className="small text-muted">{item.description}</div>}
                                                    </td>
                                                    <td>
                                                        <div className="d-flex flex-wrap gap-1">
                                                            {(item.dietaryTags ?? []).map((tag) => (
                                                                <Badge key={tag} bg="light" text="dark">
                                                                    {DIETARY_TAG_LABELS[tag] ?? tag}
                                                                </Badge>
                                                            ))}
                                                        </div>
                                                    </td>
                                                    <td className="text-end text-nowrap">{formatPrice(item.price)}</td>
                                                    <td>
                                                        <Form.Check
                                                            type="switch"
                                                            id={`available-${item.id}`}
                                                            checked={item.available}
                                                            onChange={() => handleAvailabilityToggle(item)}
                                                            disabled={busy}
                                                            label={item.available ? 'Yes' : 'No'}
                                                            aria-label={`Available: ${item.name}`}
                                                        />
                                                    </td>
                                                    <td className="text-end text-nowrap">
                                                        <Button
                                                            size="sm"
                                                            variant="outline-dark"
                                                            className="me-2"
                                                            onClick={() => startEdit(item)}
                                                            disabled={busy}
                                                        >
                                                            Edit
                                                        </Button>
                                                        <Button
                                                            size="sm"
                                                            variant="outline-danger"
                                                            onClick={() => setToDelete(item)}
                                                            disabled={busy}
                                                        >
                                                            {busy && <Spinner size="sm" animation="border" className="me-1" />}
                                                            Delete
                                                        </Button>
                                                    </td>
                                                </tr>
                                            )
                                        })}
                                        </tbody>
                                    </Table>
                                </section>
                            ))
                        )}
                    </Card.Body>
                </Card>
            </ContentContainer>

            <Modal show={Boolean(toDelete)} onHide={() => setToDelete(null)} centered>
                <Modal.Header closeButton>
                    <Modal.Title className="h5">Delete menu item</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    Remove <strong>{toDelete?.name}</strong> from the menu? Clients and waiters will no longer see it.
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="outline-secondary" onClick={() => setToDelete(null)}>
                        Cancel
                    </Button>
                    <Button variant="danger" onClick={handleDelete}>
                        Delete
                    </Button>
                </Modal.Footer>
            </Modal>
        </>
    )
}
