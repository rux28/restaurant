import { useCallback, useEffect, useMemo, useState } from 'react'
import { Alert, Badge, Button, Card, Col, Container, Form, Row, Spinner } from 'react-bootstrap'
import { apiErrorMessage } from '../api/client'
import { getPublicMenu } from '../api/publicMenu'
import AppNavbar from '../components/AppNavbar'
import { CATEGORY_LABELS, DIETARY_TAG_LABELS, DIETARY_TAGS, formatPrice, MENU_CATEGORIES } from '../constants/menu'
import { useAuth } from '../auth/useAuth'
import MenuManagementPage from './MenuManagementPage'
import { canLeaveMenuEditor, hasManagerAccess } from '../utils/menuEditing'
import './MenuPage.css'

/*
 * UC-1 Browse the menu. Open to everyone, signed in or not.
 * Items are grouped by category; the client can pick one category and any number of
 * dietary tags (an item must have every selected tag).
 */
export default function MenuPage() {
    const { profile } = useAuth()

    return (
        <>
            <AppNavbar />
            <MenuContent key={`${profile?.role ?? 'PUBLIC'}:${profile?.email ?? ''}`} profile={profile} />
        </>
    )
}

function MenuContent({ profile }) {
    const isManager = hasManagerAccess(profile)
    const [editing, setEditing] = useState(false)
    const [editorState, setEditorState] = useState({ isDirty: false, isBusy: false })
    const onEditorStateChange = useCallback((state) => setEditorState(state), [])

    const handleEditingChange = (event) => {
        if (!isManager) return

        const nextEditing = event.target.checked
        if (!nextEditing) {
            const canLeave = canLeaveMenuEditor({
                ...editorState,
                confirmDiscard: () => window.confirm('Leave menu editing? Unsaved changes will be lost.'),
            })
            if (!canLeave) return
            setEditorState({ isDirty: false, isBusy: false })
        }
        setEditing(nextEditing)
    }

    return (
        <Container className="py-4">
            <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4">
                <div>
                    <h1 className="h3 mb-1">{editing ? 'Manage menu' : 'Our menu'}</h1>
                    <p className="text-muted mb-0">
                        {editing
                            ? 'Add dishes, change prices and mark items as unavailable.'
                            : 'Pick a category or filter by dietary needs.'}
                    </p>
                </div>
                {isManager && (
                    <div className={`menu-mode-panel${editing ? ' is-editing' : ''}`} role="group" aria-labelledby="menu-mode-title">
                        <div className="menu-mode-copy">
                            <span className="menu-mode-eyebrow">Manager controls</span>
                            <h2 id="menu-mode-title" className="menu-mode-title">
                                Menu editor
                            </h2>
                            <p id="menu-mode-description" className="menu-mode-description">
                                {editing
                                    ? 'Editing mode is on. Switch off to return to the public menu.'
                                    : 'Turn on editing to add dishes, update prices, or change availability.'}
                            </p>
                        </div>
                        <Form.Check
                            type="switch"
                            id="manager-menu-edit-mode"
                            className="menu-mode-switch"
                            label="Edit menu"
                            aria-describedby="menu-mode-description"
                            checked={editing}
                            onChange={handleEditingChange}
                        />
                    </div>
                )}
            </div>

            {editing && isManager ? (
                <MenuManagementPage embedded onEditorStateChange={onEditorStateChange} />
            ) : (
                <PublicMenuContent />
            )}
        </Container>
    )
}

function PublicMenuContent() {
    const [items, setItems] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [category, setCategory] = useState('ALL')
    const [tags, setTags] = useState([])

    useEffect(() => {
        let ignore = false
        getPublicMenu()
            .then((data) => !ignore && setItems(data))
            .catch((err) => !ignore && setError(apiErrorMessage(err)))
            .finally(() => !ignore && setLoading(false))
        return () => {
            ignore = true
        }
    }, [])

    // Only offer categories and tags that at least one item has
    const categoriesInMenu = useMemo(
        () => MENU_CATEGORIES.filter((c) => items.some((item) => item.category === c)),
        [items],
    )
    const tagsInMenu = useMemo(
        () => DIETARY_TAGS.filter((t) => items.some((item) => (item.dietaryTags ?? []).includes(t))),
        [items],
    )

    const toggleTag = (tag) =>
        setTags((current) => (current.includes(tag) ? current.filter((t) => t !== tag) : [...current, tag]))

    const clearFilters = () => {
        setCategory('ALL')
        setTags([])
    }

    // [[category, items[]], ...] in menu order
    const groupedItems = useMemo(
        () =>
            categoriesInMenu
                .filter((c) => category === 'ALL' || category === c)
                .map((c) => [
                    c,
                    items
                        .filter((item) => item.category === c)
                        .filter((item) => tags.every((tag) => (item.dietaryTags ?? []).includes(tag))),
                ])
                .filter(([, categoryItems]) => categoryItems.length > 0),
        [items, categoriesInMenu, category, tags],
    )

    const filtersActive = category !== 'ALL' || tags.length > 0

    return (
        <>
            {error && <Alert variant="danger">{error}</Alert>}

            {loading ? (
                <div className="d-flex justify-content-center py-5">
                    <Spinner animation="border" role="status" />
                </div>
            ) : items.length === 0 ? (
                !error && <p className="text-muted">The menu is not available yet. Please check back soon.</p>
            ) : (
                <>
                    <div className="mb-3 d-flex flex-wrap gap-2" role="group" aria-label="Category">
                        <FilterButton active={category === 'ALL'} onClick={() => setCategory('ALL')}>
                            All
                        </FilterButton>
                        {categoriesInMenu.map((c) => (
                            <FilterButton key={c} active={category === c} onClick={() => setCategory(c)}>
                                {CATEGORY_LABELS[c]}
                            </FilterButton>
                        ))}
                    </div>

                    {tagsInMenu.length > 0 && (
                        <div className="mb-4 d-flex flex-wrap align-items-center gap-2" role="group" aria-label="Dietary tags">
                            <span className="small text-muted me-1">Dietary:</span>
                            {tagsInMenu.map((tag) => (
                                <FilterButton
                                    key={tag}
                                    size="sm"
                                    active={tags.includes(tag)}
                                    onClick={() => toggleTag(tag)}
                                >
                                    {DIETARY_TAG_LABELS[tag]}
                                </FilterButton>
                            ))}
                            {filtersActive && (
                                <Button size="sm" variant="link" className="text-muted" onClick={clearFilters}>
                                    Clear filters
                                </Button>
                            )}
                        </div>
                    )}

                    {groupedItems.length === 0 ? (
                        <Alert variant="light" className="d-flex flex-wrap align-items-center gap-2">
                            No items found.
                            <Button size="sm" variant="outline-dark" onClick={clearFilters}>
                                Clear filters
                            </Button>
                        </Alert>
                    ) : (
                        groupedItems.map(([c, categoryItems]) => (
                            <section key={c} className="mb-5">
                                <h2 className="h4 mb-3">{CATEGORY_LABELS[c]}</h2>
                                <Row xs={1} md={2} lg={3} className="g-3">
                                    {categoryItems.map((item) => (
                                        <Col key={item.id}>
                                            <MenuItemCard item={item} />
                                        </Col>
                                    ))}
                                </Row>
                            </section>
                        ))
                    )}
                </>
            )}
        </>
    )
}

function FilterButton({ active, children, ...props }) {
    return (
        <Button variant={active ? 'primary' : 'outline-dark'} aria-pressed={active} {...props}>
            {children}
        </Button>
    )
}

function MenuItemCard({ item }) {
    return (
        <Card className="h-100">
            {item.imageUrl && (
                <Card.Img
                    variant="top"
                    src={item.imageUrl}
                    alt={item.name}
                    style={{ height: 180, objectFit: 'cover' }}
                    loading="lazy"
                />
            )}
            <Card.Body className="d-flex flex-column">
                <div className="d-flex justify-content-between align-items-start gap-2">
                    <Card.Title className="h6 mb-1">{item.name}</Card.Title>
                    <span className="fw-semibold text-nowrap">{formatPrice(item.price)}</span>
                </div>
                {item.description && <Card.Text className="small text-muted mb-2">{item.description}</Card.Text>}
                {(item.dietaryTags ?? []).length > 0 && (
                    <div className="mt-auto d-flex flex-wrap gap-1">
                        {DIETARY_TAGS.filter((tag) => item.dietaryTags.includes(tag)).map((tag) => (
                            <Badge key={tag} bg="light" text="dark">
                                {DIETARY_TAG_LABELS[tag]}
                            </Badge>
                        ))}
                    </div>
                )}
            </Card.Body>
        </Card>
    )
}
