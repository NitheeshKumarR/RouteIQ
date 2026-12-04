import { useCallback, useEffect, useState } from 'react'
import { apiFetch } from '../../services/apiClient'
import {
  createSavedAddress,
  deleteSavedAddress,
  fetchCustomerAnalytics,
  fetchCustomerDashboard,
  fetchCustomerOrders,
  fetchSavedAddresses,
  lookupPublicTracking,
  type AddressDto,
  type CustomerAnalyticsData,
  type CustomerDashboardData,
  type ParcelSummary,
  type PublicTracking,
} from '../../services/parcelApi'
import type { User } from '../../types/user'
import { CreateParcelModal } from '../../components/parcel/CreateParcelModal'
import { ParcelDetailsModal } from '../../components/parcel/ParcelDetailsModal'
import { TrackingBarcode } from '../../components/parcel/TrackingBarcode'
import { ProfilePage } from '../user/ProfilePage'
import { SettingsPage } from '../user/SettingsPage'

type CustomerTab = 'dashboard' | 'orders' | 'tracking' | 'analytics' | 'addresses' | 'notifications' | 'profile' | 'settings'

type NotificationItem = {
  id: number
  title: string
  message: string
  severity: string
  read: boolean
  createdAt: string
}

export function CustomerPortal({
  user,
  onUserUpdated,
  onLogout,
}: {
  user: User
  onUserUpdated: (u: User) => void
  onLogout: () => void
}) {
  const [tab, setTab] = useState<CustomerTab>('dashboard')
  const [dashboard, setDashboard] = useState<CustomerDashboardData | null>(null)
  const [orders, setOrders] = useState<ParcelSummary[]>([])
  const [ordersPage, setOrdersPage] = useState(0)
  const [ordersTotalPages, setOrdersTotalPages] = useState(1)
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [search, setSearch] = useState('')
  const [sortBy, setSortBy] = useState('createdAt')
  const [sortDir, setSortDir] = useState('desc')
  const [analyticsDays, setAnalyticsDays] = useState(30)
  const [analytics, setAnalytics] = useState<CustomerAnalyticsData | null>(null)
  const [addresses, setAddresses] = useState<AddressDto[]>([])
  const [notifications, setNotifications] = useState<NotificationItem[]>([])
  const [trackInput, setTrackInput] = useState('')
  const [trackResult, setTrackResult] = useState<PublicTracking | null>(null)
  const [trackError, setTrackError] = useState('')
  const [showCreate, setShowCreate] = useState(false)
  const [selectedParcelId, setSelectedParcelId] = useState<number | null>(null)
  const [newAddr, setNewAddr] = useState<AddressDto>({
    label: '', recipientName: '', addressLine1: '', city: '', state: '', postalCode: '', country: 'India',
  })
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const loadDashboard = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [d, notifs] = await Promise.all([
        fetchCustomerDashboard(),
        apiFetch<NotificationItem[]>('/api/notifications').catch(() => []),
      ])
      setDashboard(d)
      setNotifications(notifs)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to load customer dashboard.')
    } finally {
      setLoading(false)
    }
  }, [])

  const loadOrders = useCallback(async () => {
    setLoading(true)
    try {
      const res = await fetchCustomerOrders({
        status: statusFilter,
        search,
        page: ordersPage,
        size: 10,
        sortBy,
        sortDir,
      })
      setOrders(res.content || [])
      setOrdersTotalPages(Math.max(1, res.totalPages || 1))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load orders.')
    } finally {
      setLoading(false)
    }
  }, [statusFilter, search, ordersPage, sortBy, sortDir])

  useEffect(() => { void loadDashboard() }, [loadDashboard])
  useEffect(() => { if (tab === 'orders') void loadOrders() }, [tab, loadOrders])
  useEffect(() => {
    if (tab === 'analytics') {
      fetchCustomerAnalytics(analyticsDays).then(setAnalytics).catch(() => {})
    }
    if (tab === 'addresses') {
      fetchSavedAddresses().then(setAddresses).catch(() => {})
    }
  }, [tab, analyticsDays])

  const handleTrack = async (e: React.FormEvent) => {
    e.preventDefault()
    setTrackError('')
    setTrackResult(null)
    if (!trackInput.trim()) return
    try {
      setTrackResult(await lookupPublicTracking(trackInput))
    } catch (err) {
      setTrackError(err instanceof Error ? err.message : 'Tracking number not found.')
    }
  }

  const handleCreateAddress = async (e: React.FormEvent) => {
    e.preventDefault()
    try {
      await createSavedAddress(newAddr)
      setNewAddr({ label: '', recipientName: '', addressLine1: '', city: '', state: '', postalCode: '', country: 'India' })
      setAddresses(await fetchSavedAddresses())
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save address.')
    }
  }

  const unreadNotifs = notifications.filter((n) => !n.read).length

  return (
    <main className="dashboard-shell page-shell">
      <aside className="dashboard-sidebar app-sidebar">
        <div className="sidebar-brand"><span className="brand-mark brand-mark-small">R</span><span className="brand-wordmark">Route<span>IQ</span></span></div>
        <nav className="sidebar-nav" aria-label="Customer navigation">
          {([
            ['dashboard', 'Dashboard'],
            ['orders', 'My Orders'],
            ['tracking', 'Track Shipment'],
            ['analytics', 'Analytics'],
            ['addresses', 'Saved Addresses'],
            ['notifications', `Notifications${unreadNotifs > 0 ? ` (${unreadNotifs})` : ''}`],
            ['profile', 'Profile'],
            ['settings', 'Settings'],
          ] as [CustomerTab, string][]).map(([key, label]) => (
            <button key={key} className={tab === key ? 'nav-item active' : 'nav-item'} type="button" onClick={() => setTab(key)}>
              {label}
            </button>
          ))}
        </nav>
        <button className="nav-item sidebar-signout" type="button" onClick={onLogout}>Sign out</button>
      </aside>

      <div className="dashboard-main page-content">
        {error && <div className="content-card" style={{ padding: 12, marginBottom: 14, color: '#B72B3D', background: 'var(--color-danger-soft)' }}>{error}</div>}

        {tab === 'dashboard' && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Customer Portal</p>
                <h1>Welcome, {user.displayName || user.username}</h1>
                <p>Book parcels, monitor live shipment status, and review delivery confirmations.</p>
              </div>
              <button className="button button-primary" type="button" onClick={() => setShowCreate(true)}>+ Create Parcel</button>
            </div>

            {loading && !dashboard ? <p>Loading dashboard...</p> : dashboard && (
              <>
                <div className="kpi-grid">
                  {[
                    ['Total Orders', dashboard.totalOrders, '#1769E8'],
                    ['Pending / Assigned', dashboard.pendingOrders, '#7354E8'],
                    ['In Transit', dashboard.inTransitOrders, '#F59A18'],
                    ['Delivered', dashboard.deliveredOrders, '#16B979'],
                    ['Delayed / Exception', dashboard.delayedOrders, '#E84654'],
                  ].map(([title, count, color]) => (
                    <div key={String(title)} className="content-card kpi-card">
                      <div className="kpi-label">{title}</div>
                      <div className="kpi-value" style={{ color: String(color) }}>{count}</div>
                    </div>
                  ))}
                </div>

                <div className="dashboard-split-grid">
                  <section className="content-card dashboard-card">
                    <div className="card-header">
                      <h2>Recent Orders</h2>
                      <button className="text-button" type="button" onClick={() => setTab('orders')}>View all</button>
                    </div>
                    {dashboard.recentOrders.length === 0 ? (
                      <p className="muted dashboard-card-empty">No parcels yet. Click "+ Create Parcel" to ship your first package.</p>
                    ) : (
                      <div className="user-table-wrap">
                        <table className="user-table user-table-compact">
                          <thead><tr><th>Tracking #</th><th>Recipient</th><th>Status</th><th></th></tr></thead>
                          <tbody>
                            {dashboard.recentOrders.map((p) => (
                              <tr key={p.id}>
                                <td style={{ whiteSpace: 'nowrap' }}><strong>{p.trackingNumber}</strong></td>
                                <td>{p.recipientName}<div style={{ fontSize: 11, color: 'var(--color-text-muted)' }}>{p.destinationCity}</div></td>
                                <td><span className="status-pill status-pill-info">{p.status}</span></td>
                                <td><button className="text-button" type="button" onClick={() => setSelectedParcelId(p.id)}>Details</button></td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </section>

                  <section className="content-card dashboard-card">
                    <div className="card-header"><h2>Recent Tracking Updates</h2></div>
                    {dashboard.recentUpdates.length === 0 ? (
                      <p className="muted dashboard-card-empty">No tracking activity recorded yet.</p>
                    ) : (
                      <div className="dashboard-card-body">
                        {dashboard.recentUpdates.slice(0, 6).map((u) => (
                          <div key={u.id} style={{ padding: 10, background: 'var(--color-surface-subtle)', borderRadius: 8, borderLeft: '3px solid var(--color-brand-500)' }}>
                            <div style={{ fontSize: 12, fontWeight: 700 }}>{u.eventType} · {new Date(u.eventTime).toLocaleString()}</div>
                            <div style={{ fontSize: 13 }}>{u.description}</div>
                          </div>
                        ))}
                      </div>
                    )}
                  </section>
                </div>
              </>
            )}
          </>
        )}

        {tab === 'orders' && (
          <>
            <div className="page-heading">
              <div><p className="eyebrow">Shipments</p><h1>My Orders</h1></div>
              <button className="button button-primary" type="button" onClick={() => setShowCreate(true)}>+ Create Parcel</button>
            </div>
            <div className="content-card" style={{ padding: 14, marginBottom: 14, display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <input className="input" style={{ maxWidth: 260 }} placeholder="Search tracking #, recipient, city..." value={search} onChange={(e) => { setSearch(e.target.value); setOrdersPage(0) }} />
              <select className="input" style={{ maxWidth: 180 }} value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setOrdersPage(0) }}>
                <option value="ALL">All Statuses</option>
                <option value="CREATED">Created</option>
                <option value="ASSIGNED">Assigned</option>
                <option value="IN_TRANSIT">In Transit</option>
                <option value="OUT_FOR_DELIVERY">Out for Delivery</option>
                <option value="REASSIGNMENT_PENDING">Reassignment Pending</option>
                <option value="REASSIGNED">Reassigned</option>
                <option value="DELIVERED">Delivered</option>
                <option value="DELAYED">Delayed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>
              <select className="input" style={{ maxWidth: 180 }} value={`${sortBy}:${sortDir}`} onChange={(e) => { const [sb, sd] = e.target.value.split(':'); setSortBy(sb); setSortDir(sd) }}>
                <option value="createdAt:desc">Newest First</option>
                <option value="createdAt:asc">Oldest First</option>
                <option value="deliveryDeadline:asc">Deadline Soonest</option>
                <option value="trackingNumber:asc">Tracking #</option>
              </select>
            </div>
            <div className="content-card" style={{ padding: 0, overflowX: 'auto' }}>
              <table className="user-table">
                <thead>
                  <tr><th>Tracking #</th><th>Recipient</th><th>Destination</th><th>Weight</th><th>Deadline</th><th>Status</th><th>Action</th></tr>
                </thead>
                <tbody>
                  {orders.length === 0 ? (
                    <tr><td colSpan={7} style={{ textAlign: 'center', padding: 24 }}>No matching orders.</td></tr>
                  ) : orders.map((o) => (
                    <tr key={o.id}>
                      <td><strong>{o.trackingNumber}</strong></td>
                      <td>{o.recipientName}</td>
                      <td>{o.destinationCity}</td>
                      <td>{o.weightKg} kg</td>
                      <td>{new Date(o.deliveryDeadline).toLocaleDateString()}</td>
                      <td><span className="status-pill status-pill-info">{o.status}</span></td>
                      <td><button className="button button-secondary" style={{ padding: '4px 10px' }} type="button" onClick={() => setSelectedParcelId(o.id)}>View Details</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 12 }}>
              <span className="muted">Page {ordersPage + 1} of {ordersTotalPages}</span>
              <div style={{ display: 'flex', gap: 8 }}>
                <button className="button button-secondary" type="button" disabled={ordersPage <= 0} onClick={() => setOrdersPage((p) => p - 1)}>Previous</button>
                <button className="button button-secondary" type="button" disabled={ordersPage + 1 >= ordersTotalPages} onClick={() => setOrdersPage((p) => p + 1)}>Next</button>
              </div>
            </div>
          </>
        )}

        {tab === 'tracking' && (
          <>
            <div className="page-heading"><div><p className="eyebrow">Live Timeline</p><h1>Track Shipment</h1></div></div>
            <form className="content-card" style={{ padding: 18, display: 'flex', gap: 10 }} onSubmit={handleTrack}>
              <input className="input" placeholder="Enter tracking number (e.g. RIQ-2026-000001)" value={trackInput} onChange={(e) => setTrackInput(e.target.value)} />
              <button className="button button-primary" type="submit">Track</button>
            </form>
            {trackError && <p style={{ color: '#B72B3D', marginTop: 10 }}>{trackError}</p>}
            {trackResult && (
              <div className="content-card" style={{ padding: 20, marginTop: 16 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, marginBottom: 14 }}>
                  <div>
                    <h2 style={{ margin: 0 }}>{trackResult.trackingNumber}</h2>
                    <p className="muted">{trackResult.destinationCity}, {trackResult.destinationCountry} · Status: <strong>{trackResult.currentStatus}</strong></p>
                  </div>
                  <TrackingBarcode value={trackResult.trackingNumber} />
                </div>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {trackResult.timeline.map((t) => (
                    <div key={t.id} style={{ padding: 10, borderLeft: '3px solid var(--color-success)', background: 'var(--color-surface-subtle)', borderRadius: 6 }}>
                      <strong>{t.eventType} ({t.status})</strong> — <span className="muted">{new Date(t.eventTime).toLocaleString()}</span>
                      <div>{t.description}</div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </>
        )}

        {tab === 'analytics' && (
          <>
            <div className="page-heading">
              <div><p className="eyebrow">Insights</p><h1>Delivery Analytics</h1></div>
              <select className="input" style={{ maxWidth: 160 }} value={analyticsDays} onChange={(e) => setAnalyticsDays(Number(e.target.value))}>
                <option value={7}>Last 7 Days</option>
                <option value={30}>Last 30 Days</option>
                <option value={90}>Last 90 Days</option>
              </select>
            </div>
            {analytics && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
                <div className="kpi-grid" style={{ marginBottom: 0 }}>
                  <div className="content-card kpi-card"><div className="kpi-label">Total ({analytics.days}d)</div><div className="kpi-value">{analytics.totalOrders}</div></div>
                  <div className="content-card kpi-card"><div className="kpi-label">Delivered</div><div className="kpi-value" style={{ color: '#16B979' }}>{analytics.deliveredCount}</div></div>
                  <div className="content-card kpi-card"><div className="kpi-label">In Transit</div><div className="kpi-value" style={{ color: '#1769E8' }}>{analytics.inTransitCount}</div></div>
                  <div className="content-card kpi-card"><div className="kpi-label">Completion Rate</div><div className="kpi-value">{analytics.completionPercentage}%</div></div>
                </div>
                <div className="content-card" style={{ padding: 18 }}>
                  <h3 style={{ margin: '0 0 12px 0' }}>Daily Activity</h3>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', height: 140 }}>
                    {analytics.deliveriesOverTime.map((d) => {
                      const h = Math.max(8, (d.created + d.delivered) * 18)
                      return (
                        <div key={d.date} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4 }}>
                          <div style={{ width: '100%', maxWidth: 28, height: Math.min(110, h), background: '#1769E8', borderRadius: '4px 4px 0 0' }} title={`${d.date}: ${d.created} created, ${d.delivered} delivered`} />
                          <span style={{ fontSize: 10, color: 'var(--color-text-muted)' }}>{d.date.slice(5)}</span>
                        </div>
                      )
                    })}
                  </div>
                </div>
              </div>
            )}
          </>
        )}

        {tab === 'addresses' && (
          <>
            <div className="page-heading"><div><p className="eyebrow">Address Book</p><h1>Saved Delivery Addresses</h1></div></div>
            <form className="content-card" style={{ padding: 18, marginBottom: 16, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }} onSubmit={handleCreateAddress}>
              <input className="input" placeholder="Label (e.g. Home)" value={newAddr.label || ''} onChange={(e) => setNewAddr({ ...newAddr, label: e.target.value })} />
              <input className="input" placeholder="Address Line 1 *" required value={newAddr.addressLine1} onChange={(e) => setNewAddr({ ...newAddr, addressLine1: e.target.value })} />
              <input className="input" placeholder="City *" required value={newAddr.city} onChange={(e) => setNewAddr({ ...newAddr, city: e.target.value })} />
              <input className="input" placeholder="State" value={newAddr.state || ''} onChange={(e) => setNewAddr({ ...newAddr, state: e.target.value })} />
              <input className="input" placeholder="Postal Code *" required value={newAddr.postalCode} onChange={(e) => setNewAddr({ ...newAddr, postalCode: e.target.value })} />
              <button className="button button-primary" type="submit">Save Address</button>
            </form>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 12 }}>
              {addresses.map((a) => (
                <div key={a.id} className="content-card" style={{ padding: 16 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <strong>{a.label || a.city}</strong>
                    <button type="button" className="text-button" style={{ color: '#B72B3D' }} onClick={() => a.id && deleteSavedAddress(a.id).then(() => setAddresses(addresses.filter((x) => x.id !== a.id)))}>Remove</button>
                  </div>
                  <div className="muted" style={{ fontSize: 13, marginTop: 6 }}>{a.addressLine1}, {a.city}, {a.state} {a.postalCode}</div>
                </div>
              ))}
            </div>
          </>
        )}

        {tab === 'notifications' && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Updates</p>
                <h1>Notifications</h1>
                <p>Stay informed on shipment progress and account updates.</p>
              </div>
              <button className="button button-secondary" type="button" onClick={() => apiFetch('/api/notifications/read-all', { method: 'PATCH' }).then(loadDashboard)}>
                Mark all read
              </button>
            </div>
            <div className="content-card dashboard-card">
              <div className="card-header">
                <h2>Recent Notifications</h2>
              </div>
              {notifications.length === 0 ? <p className="muted dashboard-card-empty">No notifications.</p> : (
                <div className="dashboard-card-body">
                  {notifications.map((n) => (
                    <div key={n.id} style={{ padding: '12px 0', borderBottom: '1px solid var(--color-border)', opacity: n.read ? 0.7 : 1 }}>
                      <strong>{n.title}</strong> · <span className="muted">{new Date(n.createdAt).toLocaleString()}</span>
                      <div>{n.message}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </>
        )}

        {tab === 'profile' && <ProfilePage user={user} onUserUpdated={onUserUpdated} onNavigate={(s) => setTab(s as CustomerTab)} />}
        {tab === 'settings' && <SettingsPage onBack={() => setTab('profile')} />}
      </div>

      <CreateParcelModal
        isOpen={showCreate}
        onClose={() => setShowCreate(false)}
        onCreated={() => { void loadDashboard(); if (tab === 'orders') void loadOrders() }}
      />
      <ParcelDetailsModal
        parcelId={selectedParcelId}
        onClose={() => setSelectedParcelId(null)}
        onUpdated={() => { void loadDashboard(); if (tab === 'orders') void loadOrders() }}
      />
    </main>
  )
}
