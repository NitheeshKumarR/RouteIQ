# RouteIQ UI

The RouteIQ frontend is a React + TypeScript + Vite application. Its shared
visual language is defined in [`src/globals.css`](./src/globals.css), based on
the home, login, admin dashboard, customer dashboard, and driver dashboard
design references in [`public/`](./public/).

## Running the app

```bash
npm install
npm run dev
```

Other useful commands:

```bash
npm run build
npm run lint
npm run preview
```

## Using the theme

`src/index.css` imports `src/globals.css`, and `main.tsx` imports `index.css`.
The theme is therefore available to every component automatically. Do not
redefine RouteIQ colors, spacing, shadows, or component states in individual
page styles. Use the existing CSS variables and utility classes instead.

### Using theme variables

Use `var(--token-name)` when a component needs a value directly:

```css
.route-summary {
  color: var(--color-text-primary);
  background: var(--color-surface-card);
  border: 1px solid var(--color-border);
  border-radius: var(--card-radius);
  box-shadow: var(--card-shadow);
}

.route-summary strong {
  color: var(--color-brand-600);
}
```

### Shared component classes

The following classes are ready to use in JSX:

```tsx
<section className="content-card">
  <header className="card-header">
    <h2>Delivery analytics</h2>
    <span className="status-pill status-pill-success">Online</span>
  </header>
</section>

<button className="button button-primary">Create delivery</button>
<button className="button button-secondary">Cancel</button>

<input className="input" placeholder="Search by tracking ID..." />
<select className="select" aria-label="Filter by status">
  <option>All statuses</option>
</select>

<span className="icon-badge icon-badge-warning">!</span>
```

Available shared classes:

- Layout: `.page-shell`, `.dashboard-shell`, `.dashboard-sidebar`,
  `.dashboard-main`
- Cards: `.content-card`, `.card-header`
- Controls: `.button`, `.button-primary`, `.button-secondary`, `.input`,
  `.select`
- Statuses: `.status-pill-success`, `.status-pill-warning`,
  `.status-pill-danger`, `.status-pill-info`
- Icons: `.icon-badge`, `.icon-badge-success`, `.icon-badge-warning`,
  `.icon-badge-info`

## Theme tokens

### Brand colors

- `--color-brand-50` through `--color-brand-900`: RouteIQ's blue scale
- `--button-primary-background`, `--button-primary-hover`,
  `--button-primary-text`: primary action colors
- `--button-secondary-background`, `--button-secondary-border`,
  `--button-secondary-text`: secondary action colors

### Text and surfaces

- `--color-text-primary`: headings and primary content
- `--color-text-secondary`: supporting content
- `--color-text-muted`: subdued labels and metadata
- `--color-text-placeholder`: input placeholders
- `--color-surface-page`: dashboard/page background
- `--color-surface-subtle`: soft panels and highlights
- `--color-surface-card`: cards, forms, and other elevated surfaces
- `--color-surface-sidebar`: dark navigation background
- `--color-surface-sidebar-hover`: sidebar hover state
- `--color-border`, `--color-border-strong`: dividers and control borders

### Semantic colors

Each semantic state has a base and soft background token:

- Success: `--color-success`, `--color-success-soft`
- Warning: `--color-warning`, `--color-warning-soft`
- Danger: `--color-danger`, `--color-danger-soft`
- Info: `--color-info`, `--color-info-soft`

### Layout, shape, elevation, and type

- `--sidebar-width`, `--page-gutter`: dashboard sizing
- `--card-radius`, `--control-radius`, `--pill-radius`: corner radii
- `--card-shadow`, `--card-shadow-hover`: card elevation
- `--focus-ring`: keyboard focus treatment
- `--font-size-xs` through `--font-size-2xl`: type scale
- `--font-weight-regular`, `--font-weight-medium`,
  `--font-weight-semibold`, `--font-weight-bold`: type weights

The default font stack starts with Inter and falls back to the operating
system sans-serif fonts. Keep new pages within this scale so all dashboards
retain the same visual hierarchy.

## Responsive behavior

The theme provides responsive defaults for dashboard shells:

- At `900px` and below, the sidebar narrows and page gutters reduce.
- At `640px` and below, the dashboard becomes a stacked layout and the
  sidebar spans the page width.

Page-specific responsive rules should extend these defaults rather than
replacing the shared tokens.
