import { useEffect, useState, type FormEvent } from 'react';
import { useAuth } from './AuthContext';
import { parcelApi, type ParcelDto, type ParcelStatusEnum, type ApiError, type CreateParcelBody } from './api';
import './App.css';

// ── Shared icon component (unchanged from original) ───────────────────────────
const paths: Record<string, string> = {
  box:    'M12 3 22 8 12 13 2 8 12 3M2 8v11l10 5 10-5V8M12 13v11M7 5.5l10 5',
  home:   'm3 10 9-7 9 7M5 9v13h14V9M9 22v-8h6v8',
  truck:  'M2 5h12v14H2ZM14 10h4l4 5v4h-8M4 20h4M16 20h4',
  check:  'm7 12 4 4 7-9M21 12a9 9 0 1 1-9-9',
  clock:  'M12 7v6l4 2M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0',
  bell:   'M5 18h14l-2-4V9a5 5 0 0 0-10 0v5l-2 4M10 22h4',
  chart:  'M4 21v-8h3v8M11 21V8h3v13M18 21V3h3v18',
  pin:    'M20 10c0 6-8 13-8 13S4 16 4 10a8 8 0 1 1 16 0M15 10a3 3 0 1 1-6 0 3 3 0 0 1 6 0',
  search: 'M17 10a7 7 0 1 1-14 0 7 7 0 0 1 14 0m-2 5 7 7',
  arrow:  'M4 12h16m-6-6 6 6-6 6',
  plus:   'M12 5v14M5 12h14',
  x:      'M18 6 6 18M6 6l12 12',
};
function Icon({ name, size = 22 }: { name: string; size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 26" fill="none"
      stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"
      aria-hidden="true">
      <path d={paths[name] || paths.box} />
    </svg>
  );
}

// ── Status helpers ────────────────────────────────────────────────────────────
const STATUS_LABELS: Record<ParcelStatusEnum, string> = {
  CREATED: 'Created', ASSIGNED: 'Assigned', IN_TRANSIT: 'In transit',
  DELAYED: 'Delayed', DELIVERED: 'Delivered', CANCELLED: 'Cancelled',
};
const STATUS_CSS: Record<ParcelStatusEnum, string> = {
  CREATED: '', ASSIGNED: 'in-transit', IN_TRANSIT: 'in-transit',
  DELAYED: 'delayed', DELIVERED: 'delivered', CANCELLED: 'cancelled',
};

function StatusBadge({ status }: { status: ParcelStatusEnum }) {
  return (
    <span className={`parcel-status ${STATUS_CSS[status]}`}>
      <span />{STATUS_LABELS[status]}
    </span>
  );
}

function formatTime(iso: string) {
  return new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
}
function formatDate(iso: string) {
  return new Date(iso).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

// ── Error banner ──────────────────────────────────────────────────────────────
function ErrorBanner({ error, onDismiss }: { error: string; onDismiss: () => void }) {
  return (
    <div style={{ background: '#ffeaed', border: '1px solid #f5b4bb', borderRadius: 8, padding: '10px 14px', fontSize: 12, color: '#b72b3d', marginBottom: 14, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
      {error}
      <button style={{ border: 0, background: 'none', fontSize: 18, color: '#b72b3d', lineHeight: 1, padding: '0 4px' }} onClick={onDismiss} aria-label="Dismiss">×</button>
    </div>
  );
}

// ── Create / Edit form modal ──────────────────────────────────────────────────
function ParcelModal({
  editing,
  onClose,
  onSaved,
}: {
  editing: ParcelDto | null; // null = new
  onClose: () => void;
  onSaved: (p: ParcelDto) => void;
}) {
  const isNew = editing === null;
  const [busy, setBusy] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState('');

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setFieldErrors({});
    setError('');
    const form = new FormData(e.currentTarget);

    // Build deadline as an ISO-8601 Instant (UTC)
    const deadlineDate = form.get('deadline') as string;
    const deadlineIso = new Date(`${deadlineDate}T23:59:59Z`).toISOString();

    const body: CreateParcelBody = {
      recipientName:   (form.get('recipientName') as string).trim(),
      recipientPhone:  (form.get('recipientPhone') as string).trim() || undefined,
      deliveryStreet:  (form.get('deliveryStreet') as string).trim(),
      deliveryCity:    (form.get('deliveryCity') as string).trim(),
      deliveryState:   (form.get('deliveryState') as string).trim() || undefined,
      deliveryPostal:  (form.get('deliveryPostal') as string).trim() || undefined,
      deliveryCountry: (form.get('deliveryCountry') as string).trim() || 'India',
      weightKg:        parseFloat(form.get('weightKg') as string),
      description:     (form.get('description') as string).trim() || undefined,
      deadline:        deadlineIso,
    };

    setBusy(true);
    try {
      const saved = isNew
        ? await parcelApi.create(body)
        : await parcelApi.update(editing.id, body);
      onSaved(saved);
    } catch (err) {
      const ae = err as ApiError;
      if (ae.fieldErrors) setFieldErrors(ae.fieldErrors);
      setError(ae.message ?? 'Save failed. Please try again.');
    } finally {
      setBusy(false);
    }
  }

  const today = new Date().toISOString().slice(0, 10);
  const defaultDeadline = editing
    ? new Date(editing.deadline).toISOString().slice(0, 10)
    : today;

  return (
    <div className="modal-backdrop"
      onClick={e => { if (e.target === e.currentTarget) onClose(); }}
      onKeyDown={e => { if (e.key === 'Escape') onClose(); }}>
      <section role="dialog" aria-modal="true" aria-labelledby="parcel-form-title" className="parcel-modal">
        <div className="card-header">
          <h2 id="parcel-form-title">{isNew ? 'Create a parcel' : 'Edit parcel'}</h2>
          <button className="close-button" aria-label="Close dialog" onClick={onClose}>×</button>
        </div>
        <form onSubmit={handleSubmit}>
          <p className="form-note">
            {isNew
              ? 'A unique tracking ID is generated by the server when you save.'
              : `${editing.trackingId} · Tracking history is always retained.`}
          </p>

          {error && <ErrorBanner error={error} onDismiss={() => setError('')} />}

          <label>Recipient name *
            <input autoFocus required maxLength={100} name="recipientName"
              defaultValue={editing?.recipientName ?? ''} />
            {fieldErrors.recipientName && <span className="form-note" style={{ color: '#b72b3d' }}>{fieldErrors.recipientName}</span>}
          </label>
          <label>Recipient phone
            <input maxLength={20} name="recipientPhone" defaultValue={editing?.recipientPhone ?? ''} />
          </label>
          <label>Delivery street *
            <textarea required maxLength={300} name="deliveryStreet"
              defaultValue={editing?.deliveryStreet ?? ''} />
            {fieldErrors.deliveryStreet && <span className="form-note" style={{ color: '#b72b3d' }}>{fieldErrors.deliveryStreet}</span>}
          </label>
          <div className="form-grid">
            <label>City *
              <input required name="deliveryCity" maxLength={80} defaultValue={editing?.deliveryCity ?? ''} />
            </label>
            <label>State
              <input name="deliveryState" maxLength={80} defaultValue={editing?.deliveryState ?? ''} />
            </label>
            <label>PIN / Postal
              <input name="deliveryPostal" maxLength={20} defaultValue={editing?.deliveryPostal ?? ''} />
            </label>
            <label>Country
              <input name="deliveryCountry" maxLength={60} defaultValue={editing?.deliveryCountry ?? 'India'} />
            </label>
            <label>Weight (kg) *
              <input type="number" required name="weightKg" min="0.1" max="1000" step="0.1"
                defaultValue={editing?.weightKg ?? 1} />
              {fieldErrors.weightKg && <span className="form-note" style={{ color: '#b72b3d' }}>{fieldErrors.weightKg}</span>}
            </label>
            <label>Delivery deadline *
              <input required type="date" name="deadline" min={today} defaultValue={defaultDeadline} />
              {fieldErrors.deadline && <span className="form-note" style={{ color: '#b72b3d' }}>{fieldErrors.deadline}</span>}
            </label>
          </div>
          <label>Description (optional)
            <textarea maxLength={500} name="description" defaultValue={editing?.description ?? ''} />
          </label>

          <p className="form-note" style={{ marginTop: 8 }}>
            Tracking ID is generated by the backend server.
            {!isNew && ' Ownership and tracking history are always preserved.'}
          </p>
          <div className="form-actions">
            <button type="button" className="button button-secondary" onClick={onClose}>Cancel</button>
            <button className="button button-primary" disabled={busy}>
              {busy ? 'Saving…' : isNew ? 'Create parcel' : 'Save changes'}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}

// ── Main Dashboard ────────────────────────────────────────────────────────────
export default function Dashboard() {
  const { user, logout } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const [page, setPage] = useState('My Orders');
  const [parcels, setParcels] = useState<ParcelDto[]>([]);
  const [totalParcels, setTotalParcels] = useState(0);
  const [loading, setLoading] = useState(false);
  const [fetchError, setFetchError] = useState('');

  // List controls
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState('');
  const [currentPage, setCurrentPage] = useState(0);

  // Selection
  const [selectedId, setSelectedId] = useState<number | null>(null);

  // Modals / notices
  const [modal, setModal] = useState<ParcelDto | 'new' | null>(null);
  const [notice, setNotice] = useState('');
  const [expanded, setExpanded] = useState(false);

  // Analytics period
  const [period, setPeriod] = useState(30);
  const analyticsNow = Date.now();

  // Load parcels from backend
  useEffect(() => {
    if (page === 'Analytics') return;
    loadParcels();
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page, query, filter, currentPage]);

  async function loadParcels() {
    setLoading(true);
    setFetchError('');
    try {
      if (isAdmin && page === 'Parcel Management') {
        const res = await parcelApi.adminSearch({
          status: filter || undefined,
          query: query || undefined,
          page: currentPage,
          size: 20,
        });
        setParcels(res.content);
        setTotalParcels(res.totalElements);
      } else {
        const res = await parcelApi.myParcels(currentPage, 20);
        setParcels(res.content);
        setTotalParcels(res.totalElements);
      }
    } catch (err) {
      const ae = err as ApiError;
      setFetchError(ae.message ?? 'Failed to load parcels. Please refresh.');
      // Never fall back to demo data
    } finally {
      setLoading(false);
    }
  }

  // Select first parcel automatically
  useEffect(() => {
    if (parcels.length > 0 && selectedId === null) {
      setSelectedId(parcels[0].id);
    }
  }, [parcels, selectedId]);

  const selected = parcels.find(p => p.id === selectedId) ?? parcels[0] ?? null;

  // Filtering (client-side refinement for search within loaded page)
  const visible = parcels.filter(p => {
    const q = query.toLowerCase();
    const matchQ = !q
      || p.trackingId.toLowerCase().includes(q)
      || p.recipientName.toLowerCase().includes(q)
      || p.deliveryCity.toLowerCase().includes(q);
    const matchF = !filter || p.status === filter;
    return matchQ && matchF;
  });

  // Recent events across all loaded parcels
  const events = parcels
    .flatMap(p => (p.trackingEvents ?? []).map(h => ({ ...h, parcelTrackingId: p.trackingId })))
    .sort((a, b) => b.occurredAt.localeCompare(a.occurredAt));

  // Analytics
  const periodParcels = parcels.filter(p =>
    new Date(p.createdAt).getTime() >= analyticsNow - period * 86400000);
  const delivered = periodParcels.filter(p => p.status === 'DELIVERED').length;

  // Stat counts
  const counts = {
    total: totalParcels,
    inTransit: parcels.filter(p => p.status === 'IN_TRANSIT' || p.status === 'ASSIGNED').length,
    delivered: parcels.filter(p => p.status === 'DELIVERED').length,
    delayed: parcels.filter(p => p.status === 'DELAYED').length,
  };

  async function handleCancel(parcel: ParcelDto) {
    if (!window.confirm(`Cancel parcel ${parcel.trackingId}? This will keep the full history.`)) return;
    try {
      const updated = await parcelApi.cancel(parcel.id, 'Cancelled by customer.');
      setParcels(prev => prev.map(p => p.id === updated.id ? updated : p));
      setNotice('Parcel cancelled. Tracking history preserved.');
    } catch (err) {
      const ae = err as ApiError;
      setNotice(`Cancel failed: ${ae.message}`);
    }
  }

  function onParcelSaved(saved: ParcelDto) {
    setParcels(prev => {
      const idx = prev.findIndex(p => p.id === saved.id);
      if (idx >= 0) {
        const next = [...prev];
        next[idx] = saved;
        return next;
      }
      return [saved, ...prev];
    });
    setSelectedId(saved.id);
    setModal(null);
    setNotice(modal === 'new'
      ? `Parcel created! Tracking ID: ${saved.trackingId}`
      : 'Parcel updated. Tracking history preserved.');
  }

  const initials = (user?.fullName ?? 'U').split(' ').map(w => w[0]).join('').toUpperCase().slice(0, 2);
  const navItems: Array<[string, string]> = isAdmin
    ? [['My Orders', 'home'], ['Parcel Management', 'box'], ['Analytics', 'chart']]
    : [['My Orders', 'home'], ['Analytics', 'chart']];

  const STATUSES: Array<[string, string]> = [
    ['', 'All status'],
    ['CREATED', 'Created'],
    ['ASSIGNED', 'Assigned'],
    ['IN_TRANSIT', 'In transit'],
    ['DELAYED', 'Delayed'],
    ['DELIVERED', 'Delivered'],
    ['CANCELLED', 'Cancelled'],
  ];

  return (
    <div className="dashboard-shell">
      {/* ── Sidebar ── */}
      <aside className="dashboard-sidebar sidebar">
        <a className="brand" href="#" onClick={() => setPage('My Orders')}>
          <span className="brand-icon"><Icon name="box" size={30} /></span>
          <span>Route<span className="brand-accent">IQ</span></span>
        </a>
        <div className="workspace-label">{isAdmin ? 'ADMIN WORKSPACE' : 'CUSTOMER WORKSPACE'}</div>
        <nav aria-label="Main navigation">
          {navItems.map(([label, icon]) => (
            <button key={label} className={`nav-item ${page === label ? 'active' : ''}`}
              onClick={() => { setPage(label); setCurrentPage(0); }}>
              <Icon name={icon} /><span>{label}</span>
              {page === label && <span className="nav-dot" />}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="support-box">
            <span className="live-dot" /> Always moving forward
            <p>Your deliveries, connected.</p>
          </div>
          <div className="sidebar-user">
            <div className="avatar">{initials}</div>
            <div>
              <strong>{user?.fullName}</strong>
              <small>{user?.role?.charAt(0) + user!.role!.slice(1).toLowerCase()} · Live</small>
            </div>
          </div>
          <button className="nav-item" style={{ marginBottom: 8 }} onClick={logout}>
            <Icon name="x" /><span>Sign out</span>
          </button>
        </div>
      </aside>

      {/* ── Main ── */}
      <main className="dashboard-main">
        {/* Page header */}
        <header className="page-header">
          <div>
            <div className="eyebrow">YOUR DELIVERY COMMAND CENTER</div>
            <h1>{page}</h1>
            <p>{page === 'Parcel Management'
              ? 'Create parcels and keep delivery details up to date.'
              : page === 'Analytics'
              ? 'A closer look at your delivery performance.'
              : 'Track and manage your deliveries, all in one place.'}</p>
          </div>
          <div className="header-actions">
            <button className="notification-button" aria-label="View recent updates"
              onClick={() => { setExpanded(!expanded); document.getElementById('recent-updates')?.scrollIntoView({ behavior: 'smooth' }); }}>
              <Icon name="bell" /><span className="notification-dot" />
            </button>
            <span className="header-divider" />
            <div className="avatar">{initials}</div>
            <span className="header-name">{user?.fullName}<small>{user?.role?.charAt(0) + user!.role!.slice(1).toLowerCase()} account</small></span>
          </div>
        </header>

        {/* Top action bar */}
        <div className="demo-banner">
          <span><span className="live-dot" /> Live data · {user?.email}</span>
          <button onClick={() => setModal('new')}>+ Create parcel</button>
        </div>

        {notice && (
          <div className="notice" role="status">
            {notice}<button aria-label="Dismiss message" onClick={() => setNotice('')}>×</button>
          </div>
        )}

        {fetchError && <ErrorBanner error={fetchError} onDismiss={() => setFetchError('')} />}

        {/* Stats */}
        <section className="stats-grid" aria-label="Order overview">
          {([
            ['Total Orders',  counts.total,     'box',   'blue',   'All your shipments'],
            ['In Transit',    counts.inTransit, 'truck', 'blue',   'On the way'],
            ['Delivered',     counts.delivered, 'check', 'green',  'At their destination'],
            ['Delayed',       counts.delayed,   'clock', 'orange', 'Keeping an eye on these'],
          ] as const).map(([label, count, icon, color, hint]) => (
            <article className="content-card stat" key={label}>
              <div className={`stat-icon ${color}`}><Icon name={icon} size={29} /></div>
              <div>
                <span className="stat-label">{label}</span>
                <strong>{count}</strong>
                <small>{hint}</small>
              </div>
            </article>
          ))}
        </section>

        {/* Orders + Tracking */}
        {page !== 'Analytics' && (
          <div className="orders-grid">
            {/* Parcel list */}
            <section className="content-card orders-card">
              <div className="card-header">
                <h2><Icon name="box" />{page === 'Parcel Management' ? 'All Parcels' : 'Your Orders'}
                  <span className="count-chip">{visible.length}</span>
                </h2>
                <div className="table-controls">
                  <label className="search-control">
                    <Icon name="search" size={16} />
                    <input aria-label="Search parcels" placeholder="Search ID, name, city…"
                      value={query} onChange={e => { setQuery(e.target.value); setCurrentPage(0); }} />
                  </label>
                  <select aria-label="Filter by status" value={filter}
                    onChange={e => { setFilter(e.target.value); setCurrentPage(0); }}>
                    {STATUSES.map(([val, label]) => <option key={val} value={val}>{label}</option>)}
                  </select>
                </div>
              </div>

              <div className="table-scroll">
                {loading ? (
                  <div className="empty-state"><p>Loading parcels…</p></div>
                ) : (
                  <table>
                    <thead>
                      <tr>
                        <th>SHIPMENT / RECIPIENT</th>
                        <th>DESTINATION</th>
                        <th>STATUS</th>
                        <th><span className="sr-only">Actions</span></th>
                      </tr>
                    </thead>
                    <tbody>
                      {visible.map(p => (
                        <tr key={p.id} className={p.id === selectedId ? 'selected-row' : ''}>
                          <td>
                            <button className="order-link" onClick={() => setSelectedId(p.id)}>{p.trackingId}</button>
                            <span className="cell-secondary">{p.recipientName}</span>
                          </td>
                          <td>
                            {p.deliveryCity}
                            <span className="cell-secondary">
                              {p.weightKg} kg · Due {formatDate(p.deadline)}
                            </span>
                          </td>
                          <td><StatusBadge status={p.status} /></td>
                          <td>
                            {isAdmin || page === 'Parcel Management' ? (
                              <div style={{ display: 'flex', gap: 8 }}>
                                <button className="text-button" onClick={() => setModal(p)}>Edit</button>
                                {p.status === 'CREATED' && (
                                  <button className="text-button" style={{ color: '#b72b3d' }} onClick={() => handleCancel(p)}>Cancel</button>
                                )}
                              </div>
                            ) : (
                              <button className="row-arrow" aria-label={`Track ${p.trackingId}`}
                                onClick={() => setSelectedId(p.id)}>
                                <Icon name="arrow" size={16} />
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
                {!loading && !visible.length && !fetchError && (
                  <div className="empty-state">
                    <Icon name="box" size={42} />
                    <h3>No parcels found</h3>
                    <p>{totalParcels > 0 ? 'Try another search or status filter.' : 'Create your first parcel to get started.'}</p>
                    <button className="text-button" onClick={() => { setQuery(''); setFilter(''); }}>Clear filters</button>
                  </div>
                )}
              </div>

              <div className="table-footer">
                Showing {visible.length} of {totalParcels} parcels
                <span>
                  {currentPage > 0 && (
                    <button className="text-button" onClick={() => setCurrentPage(p => p - 1)} style={{ marginRight: 8 }}>← Prev</button>
                  )}
                  <span className="live-dot" /> Live data
                  {totalParcels > (currentPage + 1) * 20 && (
                    <button className="text-button" onClick={() => setCurrentPage(p => p + 1)} style={{ marginLeft: 8 }}>Next →</button>
                  )}
                </span>
              </div>
            </section>

            {/* Tracking panel */}
            <section className="content-card tracking-card">
              <div className="card-header">
                <h2><Icon name="pin" />Shipment Tracking</h2>
                <span className="tiny-label">ILLUSTRATIVE ROUTE</span>
              </div>
              {selected ? (
                <>
                  <div className="tracking-map">
                    <svg className="map-art" viewBox="0 0 500 160" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
                      <defs>
                        <pattern id="streets" width="85" height="65" patternTransform="rotate(-28)" patternUnits="userSpaceOnUse">
                          <rect width="85" height="65" fill="#eef3fb" />
                          <path d="M0 0h85 M0 0v65 M35 0v65" stroke="white" strokeWidth="9" />
                        </pattern>
                      </defs>
                      <rect width="500" height="160" fill="url(#streets)" />
                      <path d="M50 125C110 130 120 55 200 75S300 120 355 40" fill="none" stroke="#bed5fd" strokeWidth="16" />
                      <path d="M50 125C110 130 120 55 200 75S300 120 355 40" fill="none" stroke="#1769e8" strokeWidth="3" strokeDasharray="6 5" />
                      <circle cx="50" cy="125" r="7" fill="white" stroke="#1769e8" strokeWidth="4" />
                      <circle cx="355" cy="40" r="14" fill="#1769e8" stroke="white" strokeWidth="5" />
                    </svg>
                    <span className="map-caption"><Icon name="pin" size={13} />{selected.deliveryCity} · Illustrative route</span>
                  </div>
                  <div className="tracking-content">
                    <div className="tracking-heading">
                      <div>
                        <small>TRACKING NUMBER</small>
                        <strong>{selected.trackingId}</strong>
                      </div>
                      <StatusBadge status={selected.status} />
                    </div>
                    <p className="address-line">{selected.recipientName} · {selected.deliveryStreet}, {selected.deliveryCity}</p>
                    <div className="tracking-meta">
                      <span>Assigned driver<strong>{selected.assignedDriverName ?? 'Awaiting dispatch'}</strong></span>
                      <span>Deadline<strong>{formatDate(selected.deadline)}</strong></span>
                      <span>Weight<strong>{selected.weightKg} kg</strong></span>
                    </div>
                    {/* Timeline – most recent first */}
                    {selected.trackingEvents && selected.trackingEvents.length > 0 ? (
                      <ol className="timeline">
                        {[...selected.trackingEvents].reverse().map((h, i) => (
                          <li key={h.id} className={i === 0 ? 'current' : ''}>
                            <span className="timeline-dot" />
                            <div>
                              <strong>{h.statusLabel}</strong>
                              <time>{formatTime(h.occurredAt)}</time>
                              <p>{h.description}</p>
                            </div>
                          </li>
                        ))}
                      </ol>
                    ) : (
                      <div className="empty-state" style={{ padding: '20px 0' }}>
                        <p>Select a parcel and click its tracking ID to load full history.</p>
                        {selected && !selected.trackingEvents && (
                          <button className="text-button" onClick={async () => {
                            try {
                              const full = await parcelApi.getById(selected.id);
                              setParcels(prev => prev.map(p => p.id === full.id ? full : p));
                            } catch { /* ignore */ }
                          }}>Load history →</button>
                        )}
                      </div>
                    )}
                  </div>
                </>
              ) : (
                <div className="empty-state">
                  <Icon name="pin" size={40} />
                  <p>Select a parcel to view its tracking history.</p>
                </div>
              )}
            </section>
          </div>
        )}

        {/* Bottom grid: Recent updates + Analytics */}
        <div className={`bottom-grid ${page === 'Analytics' ? 'analytics-page' : ''}`}>
          <section className="content-card" id="recent-updates">
            <div className="card-header">
              <h2><Icon name="bell" />Recent Updates</h2>
              <button className="text-button" onClick={() => setExpanded(!expanded)}>
                {expanded ? 'Show less' : 'View all'} &rarr;
              </button>
            </div>
            <div className="updates">
              {events.slice(0, expanded ? events.length : 3).map((e, i) => (
                <div className="update" key={`${e.id}-${i}`}>
                  <span className={`update-icon ${e.status === 'DELAYED' ? 'orange' : 'blue'}`}>
                    <Icon name={e.status === 'DELAYED' ? 'clock' : 'box'} size={17} />
                  </span>
                  <div>
                    <strong>
                      {e.status === 'DELAYED' ? 'Delivery update'
                        : e.status === 'DELIVERED' ? 'Delivered successfully'
                        : 'Shipment update'}
                    </strong>
                    <p>{e.parcelTrackingId} · {e.description}</p>
                    <time>{formatTime(e.occurredAt)}</time>
                  </div>
                </div>
              ))}
              {!events.length && (
                <div className="empty-state">Your parcel updates will appear here once parcels are loaded.</div>
              )}
            </div>
          </section>

          <section className="content-card">
            <div className="card-header">
              <h2><Icon name="chart" />Delivery Analytics</h2>
              <div className="period-controls">
                {[30, 90, 365].map(n => (
                  <button key={n} className={period === n ? 'chosen' : ''} onClick={() => setPeriod(n)}>
                    {n === 365 ? '1 Year' : `${n} Days`}
                  </button>
                ))}
              </div>
            </div>
            <div className="analytics-content">
              <div className="analytics-summary">
                <strong>
                  {periodParcels.length ? Math.round(delivered / periodParcels.length * 100) : 0}
                  <span>%</span>
                </strong>
                <p>Delivered share<small>of parcels in this period</small></p>
              </div>
              <div className="bar-chart" role="img" aria-label="Parcel status bar chart">
                {(['CREATED', 'ASSIGNED', 'IN_TRANSIT', 'DELAYED', 'DELIVERED', 'CANCELLED'] as ParcelStatusEnum[]).map(s => {
                  const count = periodParcels.filter(p => p.status === s).length;
                  return (
                    <div className="bar-column" key={s}>
                      <span>{count}</span>
                      <div className={`chart-bar ${s === 'DELIVERED' ? 'green-bar' : s === 'DELAYED' ? 'orange-bar' : ''}`}
                        style={{ height: `${Math.max(3, count / Math.max(1, periodParcels.length) * 90)}px` }} />
                      <small>{STATUS_LABELS[s]}</small>
                    </div>
                  );
                })}
              </div>
            </div>
          </section>
        </div>

        <footer className="page-footer">
          <span>RouteIQ <span> / </span> Every parcel. Every mile.</span>
          <span>Parcel &amp; Customer Management · Member 2 – Manisha</span>
        </footer>
      </main>

      {/* Create / Edit modal */}
      {modal !== null && (
        <ParcelModal
          editing={modal === 'new' ? null : modal}
          onClose={() => setModal(null)}
          onSaved={onParcelSaved}
        />
      )}
    </div>
  );
}
