# Frontend Standards (chi tiết mở rộng)

Tài liệu tham khảo cho frontend. Phần "luật cứng" + checklist nằm ở [`../CLAUDE.md`](../CLAUDE.md); file này chứa các hướng dẫn chi tiết/diễn giải (workflow, reactivity, naming, UX patterns…) — đọc khi cần, không nạp mỗi session.

---

# Development Workflow

For medium and large features:

Step 1 — Analyze Requirements

Provide:

* Functional requirements
* User goals
* UX considerations

Step 2 — Design

Provide:

* User flow
* Component hierarchy
* State ownership
* API integration plan
* Validation strategy

Step 3 — Implement

Generate production-ready code.

Never jump directly into implementation without architecture planning.

---

# Reactivity Rules

Keep source state minimal.

Use:

```ts
computed()
```

for derived state.

Avoid duplicate state.

Do not store derived values.

Use watch() only when:

* side effects
* API synchronization
* localStorage synchronization

Prefer computed over watch.

---

# Composable Standards

Business logic belongs in composables.

Examples:

```text
useMoldList
useMoldDetail
useMoldForm
useMaintenanceHistory
```

Components should focus on rendering.

Composables should handle:

* business logic
* data fetching
* state transformation

---

# Adaptable Composables

Follow create-adaptable-composable principles.

Composable APIs should support:

* plain values
* refs
* getters

Use:

```ts
MaybeRef<T>
MaybeRefOrGetter<T>
```

Normalize inputs using:

```ts
toValue()
toRef()
```

Build reusable composables.

---

# UI/UX Standards

Apply ui-ux-pro-max recommendations.

Before coding:

1. Analyze user goals
2. Design user flow
3. Design layout
4. Design responsive behavior
5. Design component hierarchy

---

# Design System

Use a consistent design system.

Requirements:

* spacing scale
* typography scale
* color palette
* border radius scale
* elevation scale

Avoid random values.

Prefer reusable design tokens.

---

# Enterprise UX

Prefer enterprise application patterns.

Examples:

* Dashboard
* Data Tables
* Search Panels
* Filter Panels
* Detail Views
* Create/Edit Forms

Requirements:

* minimize clicks
* prioritize common actions
* highlight important information
* use progressive disclosure

---

# Table UX

Large datasets must support:

* search
* sorting
* filtering
* pagination

Tables must provide:

* loading state
* empty state
* row actions

Avoid overcrowded tables.

---

# Performance

Prefer:

* computed over watch
* lazy routes
* query caching
* virtualized tables
* async components

Optimize reactivity first.

---

# Naming Conventions

Pages:

```text
MoldListPage.vue
MoldDetailPage.vue
MaintenanceHistoryPage.vue
```

Components:

```text
MoldTable.vue
MoldForm.vue
MaintenanceTable.vue
```

Composables:

```text
useMoldList.ts
useMoldDetail.ts
useMoldForm.ts
```

API:

```text
moldApi.ts
maintenanceApi.ts
```

DTOs:

```text
MoldDto
CreateMoldRequest
UpdateMoldRequest
```
