import { useCallback, useEffect, useState } from 'react'
import { apiFetch } from '../../services/apiClient'
import type { User } from '../../types/user'
import { FormMessage } from '../../components/auth/FormMessage'
import { ProfilePage } from '../user/ProfilePage'
import { SettingsPage } from '../user/SettingsPage'

type DriverTab = 'dashboard' | 'deliveries' | 'report' | 'incidents' | 'notifications' | 'history' | 'profile' | 'settings'

type DriverDashboard = {
  driverId: number
  driverName: string
  approvalStatus: string
  availabilityStatus: string
  currentVehiclePlate?: string
  currentVehicleType?: string
  activeAssignmentId?: number
  activeAssignmentCode?: string
  activeRouteCode?: string
  totalAssignedDeliveries: number
  pendingDeliveries: number
  inProgressDeliveries: number
  completedDeliveries: number
  failedOrExceptionDeliveries: number
  activeIncidentsCount: number
  pendingReassignmentsCount: number
  unreadNotificationsCount: number
  recentNotifications: NotificationItem[]
  recentActivity: DeliveryEventItem[]
}

type AssignedDelivery = {
  parcelId: number
  trackingNumber: string
  assignmentId: number
  assignmentCode: string
  routeId?: number
  stopOrder?: number
  stopStatus?: string
  parcelStatus: string
  recipientName: string
  recipientPhone: string
  addressLine1: string
  city: string
  state?: string
  postalCode: string
  weightKg: number
  deliveryInstructions?: string
  deliveryDeadline: string
  vehiclePlate: string
  estimatedArrival?: string
  podSubmitted: boolean
}

type IncidentItem = {
  id: number
  incidentCode: string
  incidentType: string
  severity: string
  priorityScore: number
  priorityReason: string
  description: string
  location?: string
  status: string
  adminRemarks?: string
  resolutionNotes?: string
  createdAt: string
}

type ReassignmentItem = {
  id: number
  requestCode: string
  incidentCode: string
  originalAssignmentCode: string
  originalDriverName: string
  proposedDriverName?: string
  proposedVehiclePlate?: string
  reason: string
  status: string
  adminRemarks?: string
  createdAt: string
}

type NotificationItem = {
  id: number
  title: string
  message: string
  severity: string
  read: boolean
  createdAt: string
}

type DeliveryEventItem = {
  id: number
  parcelTrackingNumber?: string
  eventType: string
  description: string
  location?: string
  eventTime: string
}

type PerformanceStats = {
  totalCompleted: number
  totalFailedOrExceptions: number
  onTimeDeliveries: number
  onTimeRatePercentage: number
  incidentsReported: number
}

export function DriverPortal({
  user,
  onUserUpdated,
  onLogout,
}: {
  user: User
  onUserUpdated: (u: User) => void
  onLogout: () => void
}) {
  const isApproved = user.driverApprovalStatus === 'APPROVED' && user.accountStatus === 'ACTIVE'
  const [tab, setTab] = useState<DriverTab>(isApproved ? 'dashboard' : 'profile')
  const [dashboard, setDashboard] = useState<DriverDashboard | null>(null)
  const [deliveries, setDeliveries] = useState<AssignedDelivery[]>([])
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [incidents, setIncidents] = useState<IncidentItem[]>([])
  const [reassignments, setReassignments] = useState<ReassignmentItem[]>([])
  const [notifications, setNotifications] = useState<NotificationItem[]>([])
  const [history, setHistory] = useState<DeliveryEventItem[]>([])
  const [perf, setPerf] = useState<PerformanceStats | null>(null)
  const [error, setError] = useState('')
  const [msg, setMsg] = useState('')

  // Incident form
  const [incType, setIncType] = useState('VEHICLE_BREAKDOWN')
  const [incSeverity, setIncSeverity] = useState('HIGH')
  const [incLocation, setIncLocation] = useState('')
  const [incDescription, setIncDescription] = useState('')
  const [incBlocks, setIncBlocks] = useState(true)

  // POD Modal
  const [podTarget, setPodTarget] = useState<AssignedDelivery | null>(null)
  const [podRecipient, setPodRecipient] = useState('')
  const [podConfirmed, setPodConfirmed] = useState(true)
  const [podRemarks, setPodRemarks] = useState('')
  const [podFile, setPodFile] = useState<File | null>(null)

  const loadAll = useCallback(async () => {
    if (!isApproved) return
    setError('')
    try {
      const [d, delivs, incs, reasg, notifs, hist, p] = await Promise.all([
        apiFetch<DriverDashboard>('/api/driver-operations/dashboard'),
        apiFetch<AssignedDelivery[]>(`/api/driver-operations/deliveries${statusFilter !== 'ALL' ? `?status=${statusFilter}` : ''}`),
        apiFetch<IncidentItem[]>('/api/incidents'),
        apiFetch<ReassignmentItem[]>('/api/reassignments'),
        apiFetch<NotificationItem[]>('/api/notifications'),
        apiFetch<DeliveryEventItem[]>('/api/driver-operations/history'),
        apiFetch<PerformanceStats>('/api/driver-operations/performance'),
      ])
      setDashboard(d)
      setDeliveries(delivs)
      setIncidents(incs)
      setReassignments(reasg)
      setNotifications(notifs)
      setHistory(hist)
      setPerf(p)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to load driver workspace.')
    }
  }, [isApproved, statusFilter])

  useEffect(() => { void loadAll() }, [loadAll])

  if (!isApproved) {
    return (
      <main className="dashboard-shell page-shell">
        <aside className="dashboard-sidebar app-sidebar">
          <div className="sidebar-brand"><span className="brand-mark brand-mark-small">R</span><span className="brand-wordmark">Route<span>IQ</span></span></div>
          <nav className="sidebar-nav">
            <button className="nav-item active" type="button">Application Status</button>
          </nav>
          <button className="nav-item sidebar-signout" type="button" onClick={onLogout}>Sign out</button>
        </aside>
        <div className="dashboard-main page-content">
          <div className="content-card" style={{ padding: 24, marginBottom: 18 }}>
            <p className="eyebrow">Driver Verification</p>
            <h1 style={{ margin: '4px 0 8px 0' }}>
              Application Status: {user.driverApprovalStatus || user.accountStatus || 'PENDING'}
            </h1>
            <p className="muted">
              {user.driverApprovalStatus === 'REJECTED'
                ? `Your driver application was rejected. Reason: ${user.driverRejectionReason || 'See administrator remarks.'}`
                : 'Your driver account is awaiting administrator verification of your driving licence. Operational routes will unlock once approved.'}
            </p>
          </div>
          <ProfilePage user={user} onUserUpdated={onUserUpdated} />
        </div>
      </main>
    )
  }

  const handleAvailability = async (next: string) => {
    setError('')
    setMsg('')
    try {
      await apiFetch('/api/driver-operations/availability', {
        method: 'PATCH',
        body: JSON.stringify({ availabilityStatus: next }),
      })
      setMsg(`Availability updated to ${next}.`)
      await loadAll()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not update availability.')
    }
  }

  const handleProgress = async (d: AssignedDelivery, action: string) => {
    setError('')
    setMsg('')
    let reason = ''
    if (action === 'DELIVERY_FAILED' || action === 'DELIVERY_EXCEPTION') {
      const promptRes = window.prompt(`Enter mandatory reason for ${action}:`, '')
      if (!promptRes || !promptRes.trim()) return
      reason = promptRes.trim()
    }
    try {
      await apiFetch(`/api/driver-operations/deliveries/${d.parcelId}/progress`, {
        method: 'POST',
        body: JSON.stringify({ action, reason, location: d.city }),
      })
      setMsg(`Parcel ${d.trackingNumber} updated (${action}).`)
      await loadAll()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Progress update failed.')
    }
  }

  const handlePodSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!podTarget) return
    setError('')
    setMsg('')
    try {
      const fd = new FormData()
      fd.append('action', 'DELIVERED')
      fd.append('recipientName', podRecipient.trim())
      fd.append('recipientConfirmed', String(podConfirmed))
      fd.append('remarks', podRemarks.trim())
      fd.append('location', podTarget.city)
      if (podFile) fd.append('file', podFile)

      await apiFetch(`/api/driver-operations/deliveries/${podTarget.parcelId}/progress`, {
        method: 'POST',
        body: fd,
      })
      setPodTarget(null)
      setPodRecipient('')
      setPodRemarks('')
      setPodFile(null)
      setMsg(`Delivery completed and Proof of Delivery saved for ${podTarget.trackingNumber}.`)
      await loadAll()
    } catch (e2) {
      setError(e2 instanceof Error ? e2.message : 'POD submission failed.')
    }
  }

  const handleReportIncident = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    setMsg('')
    if (!incDescription.trim()) {
      setError('Incident description is required.')
      return
    }
    try {
      const res = await apiFetch<IncidentItem>('/api/incidents', {
        method: 'POST',
        body: JSON.stringify({
          incidentType: incType,
          severity: incSeverity,
          description: incDescription.trim(),
          location: incLocation.trim() || undefined,
          assignmentId: dashboard?.activeAssignmentId || undefined,
          blocksDelivery: incBlocks,
        }),
      })
      setIncDescription('')
      setIncLocation('')
      setMsg(`Incident ${res.incidentCode} reported to administrators.`)
      setTab('incidents')
      await loadAll()
    } catch (e2) {
      setError(e2 instanceof Error ? e2.message : 'Failed to report incident.')
    }
  }

  const unreadCount = notifications.filter((n) => !n.read).length

  return (
    <main className="dashboard-shell page-shell">
      <aside className="dashboard-sidebar app-sidebar">
        <div className="sidebar-brand"><span className="brand-mark brand-mark-small">R</span><span className="brand-wordmark">Route<span>IQ</span></span></div>
        <nav className="sidebar-nav" aria-label="Driver navigation">
          {([
            ['dashboard', 'Driver Dashboard'],
            ['deliveries', 'Assigned Deliveries'],
            ['report', 'Report Disruption'],
            ['incidents', 'My Incidents & Recovery'],
            ['notifications', `Notifications${unreadCount > 0 ? ` (${unreadCount})` : ''}`],
            ['history', 'Delivery History'],
            ['profile', 'Profile'],
            ['settings', 'Settings'],
          ] as [DriverTab, string][]).map(([key, label]) => (
            <button key={key} className={tab === key ? 'nav-item active' : 'nav-item'} type="button" onClick={() => setTab(key)}>
              {label}
            </button>
          ))}
        </nav>
        <button className="nav-item sidebar-signout" type="button" onClick={onLogout}>Sign out</button>
      </aside>

      <div className="dashboard-main page-content">
        {error && <FormMessage message={error} />}
        {msg && <FormMessage message={msg} tone="success" />}

        {tab === 'dashboard' && dashboard && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Driver Operations</p>
                <h1>{dashboard.driverName}</h1>
                <p>
                  Availability: <strong>{dashboard.availabilityStatus}</strong>
                  {dashboard.currentVehiclePlate ? ` · Vehicle: ${dashboard.currentVehiclePlate} (${dashboard.currentVehicleType})` : ''}
                  {dashboard.activeRouteCode ? ` · Active Route: ${dashboard.activeRouteCode}` : ''}
                </p>
              </div>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {['AVAILABLE', 'BUSY', 'UNAVAILABLE', 'OFFLINE'].map((st) => (
                  <button
                    key={st}
                    type="button"
                    className={dashboard.availabilityStatus === st ? 'button button-primary' : 'button button-secondary'}
                    style={{ padding: '6px 12px', fontSize: 12 }}
                    onClick={() => handleAvailability(st)}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>

            <div className="kpi-grid">
              {[
                ['Assigned', dashboard.totalAssignedDeliveries, '#1769E8'],
                ['Pending', dashboard.pendingDeliveries, '#7354E8'],
                ['In Progress', dashboard.inProgressDeliveries, '#F59A18'],
                ['Completed', dashboard.completedDeliveries, '#16B979'],
                ['Failed / Delayed', dashboard.failedOrExceptionDeliveries, '#E84654'],
                ['Active Incidents', dashboard.activeIncidentsCount, '#E84654'],
              ].map(([label, val, color]) => (
                <div key={String(label)} className="content-card kpi-card">
                  <div className="kpi-label">{label}</div>
                  <div className="kpi-value" style={{ color: String(color) }}>{val}</div>
                </div>
              ))}
            </div>

            <div className="dashboard-split-grid">
              <div className="content-card dashboard-card">
                <div className="card-header"><h2>Recent Notifications</h2></div>
                {dashboard.recentNotifications.length === 0 ? <p className="muted dashboard-card-empty">No notifications.</p> : (
                  <div className="dashboard-card-body">
                    {dashboard.recentNotifications.map((n) => (
                      <div key={n.id} style={{ padding: '8px 0', borderBottom: '1px solid var(--color-border)' }}>
                        <strong>{n.title}</strong>
                        <div style={{ fontSize: 13 }}>{n.message}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
              <div className="content-card dashboard-card">
                <div className="card-header"><h2>Recent Activity</h2></div>
                {dashboard.recentActivity.length === 0 ? <p className="muted dashboard-card-empty">No events recorded yet.</p> : (
                  <div className="dashboard-card-body">
                    {dashboard.recentActivity.map((ev) => (
                      <div key={ev.id} style={{ padding: '8px 0', borderBottom: '1px solid var(--color-border)' }}>
                        <strong style={{ fontSize: 12 }}>{ev.eventType}</strong>
                        <div style={{ fontSize: 13 }}>{ev.description}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </>
        )}

        {tab === 'deliveries' && (
          <>
            <div className="page-heading">
              <div><p className="eyebrow">Route Execution</p><h1>Assigned Deliveries</h1></div>
              <select className="input" style={{ maxWidth: 200 }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                <option value="ALL">All Deliveries</option>
                <option value="ASSIGNED">Assigned</option>
                <option value="OUT_FOR_DELIVERY">Out for Delivery</option>
                <option value="IN_TRANSIT">In Transit</option>
                <option value="DELIVERED">Delivered</option>
                <option value="DELAYED">Delayed</option>
              </select>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {deliveries.length === 0 ? (
                <div className="content-card" style={{ padding: 24 }}>No deliveries assigned to you right now.</div>
              ) : deliveries.map((d) => (
                <div key={d.parcelId} className="content-card" style={{ padding: 16, display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, alignItems: 'center' }}>
                  <div>
                    <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      {d.stopOrder != null && <span className="status-pill status-pill-info">Stop #{d.stopOrder}</span>}
                      <strong>{d.trackingNumber}</strong>
                      <span className="status-pill status-pill-success">{d.parcelStatus}</span>
                    </div>
                    <div style={{ fontSize: 13, marginTop: 6 }}>
                      <strong>{d.recipientName}</strong> ({d.recipientPhone}) · {d.addressLine1}, {d.city} {d.postalCode}
                    </div>
                    <div className="muted" style={{ fontSize: 12, marginTop: 2 }}>
                      {d.weightKg} kg · Vehicle: {d.vehiclePlate} {d.estimatedArrival ? `· ETA ${d.estimatedArrival}` : ''}
                      {d.deliveryInstructions ? ` · Note: ${d.deliveryInstructions}` : ''}
                    </div>
                  </div>
                  {d.parcelStatus !== 'DELIVERED' && d.parcelStatus !== 'CANCELLED' && (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <button type="button" className="button button-secondary" style={{ padding: '6px 10px', fontSize: 12 }} onClick={() => handleProgress(d, 'ROUTE_STARTED')}>Start Route</button>
                      <button type="button" className="button button-secondary" style={{ padding: '6px 10px', fontSize: 12 }} onClick={() => handleProgress(d, 'ARRIVED')}>Arrived</button>
                      <button type="button" className="button button-primary" style={{ padding: '6px 10px', fontSize: 12 }} onClick={() => { setPodTarget(d); setPodRecipient(d.recipientName) }}>Complete + POD</button>
                      <button type="button" className="button" style={{ padding: '6px 10px', fontSize: 12, background: 'var(--color-danger-soft)', color: '#B72B3D', border: '1px solid #FCA5A5' }} onClick={() => handleProgress(d, 'DELIVERY_FAILED')}>Failed</button>
                    </div>
                  )}
                </div>
              ))}
            </div>
          </>
        )}

        {tab === 'report' && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Safety &amp; Operations</p>
                <h1>Report a Disruption</h1>
                <p>Notify administrators of route delays, breakdowns, or delivery exceptions.</p>
              </div>
            </div>
            <div className="content-card dashboard-card" style={{ maxWidth: 680 }}>
              <div className="card-header"><h2>Disruption Details</h2></div>
              <div className="dashboard-card-body" style={{ padding: 22 }}>
                <div style={{ padding: 12, borderRadius: 10, background: 'var(--color-danger-soft)', border: '1px solid #FCA5A5', color: '#B72B3D', fontSize: 13 }}>
                  <strong>Safety Notice:</strong> For medical emergencies or road accidents, contact local emergency services (112 / 911) immediately. Reporting through RouteIQ does not replace emergency services.
                </div>
                <form onSubmit={handleReportIncident} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                  <div className="form-grid">
                    <div className="form-field">
                      <label>Incident Type</label>
                      <select className="input" value={incType} onChange={(e) => setIncType(e.target.value)}>
                        <option value="VEHICLE_BREAKDOWN">Vehicle Breakdown</option>
                        <option value="ROAD_ACCIDENT">Road Accident</option>
                        <option value="ROAD_BLOCKAGE">Road Blockage</option>
                        <option value="VEHICLE_DAMAGE">Vehicle Damage</option>
                        <option value="MEDICAL_EMERGENCY">Medical Emergency</option>
                        <option value="DELIVERY_EXCEPTION">Delivery Exception</option>
                        <option value="OTHER">Other</option>
                      </select>
                    </div>
                    <div className="form-field">
                      <label>Severity</label>
                      <select className="input" value={incSeverity} onChange={(e) => setIncSeverity(e.target.value)}>
                        <option value="LOW">LOW</option>
                        <option value="MEDIUM">MEDIUM</option>
                        <option value="HIGH">HIGH</option>
                        <option value="CRITICAL">CRITICAL</option>
                      </select>
                    </div>
                  </div>
                  <div className="form-field">
                    <label>Current Location</label>
                    <input className="input" placeholder="e.g. Guindy Industrial Estate, Chennai" value={incLocation} onChange={(e) => setIncLocation(e.target.value)} />
                  </div>
                  <div className="form-field">
                    <label>Description *</label>
                    <textarea className="input" rows={3} value={incDescription} onChange={(e) => setIncDescription(e.target.value)} placeholder="Describe the issue and impact on remaining parcels..." />
                  </div>
                  <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 14 }}>
                    <input type="checkbox" checked={incBlocks} onChange={(e) => setIncBlocks(e.target.checked)} />
                    This disruption blocks me from completing remaining deliveries
                  </label>
                  <button className="button button-primary" type="submit">Submit Disruption Report</button>
                </form>
              </div>
            </div>
          </>
        )}

        {tab === 'incidents' && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Recovery</p>
                <h1>My Incidents &amp; Recovery</h1>
                <p>Track reported disruptions and replacement assignments.</p>
              </div>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
              <div className="content-card dashboard-card">
                <div className="card-header"><h2>My Reported Incidents</h2></div>
                {incidents.length === 0 ? <p className="muted dashboard-card-empty">No incidents reported.</p> : (
                  <div className="dashboard-card-body">
                    {incidents.map((i) => (
                      <div key={i.id} style={{ padding: '12px 0', borderBottom: '1px solid var(--color-border)' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                          <strong>{i.incidentCode} · {i.incidentType} ({i.severity})</strong>
                          <span className="status-pill status-pill-info">{i.status}</span>
                        </div>
                        <div style={{ fontSize: 14, marginTop: 4 }}>{i.description}</div>
                        {i.adminRemarks && <div className="muted" style={{ fontSize: 12, marginTop: 2 }}>Admin remarks: {i.adminRemarks}</div>}
                      </div>
                    ))}
                  </div>
                )}
              </div>
              <div className="content-card dashboard-card">
                <div className="card-header"><h2>Reassignment &amp; Recovery Status</h2></div>
                {reassignments.length === 0 ? <p className="muted dashboard-card-empty">No reassignment requests.</p> : (
                  <div className="dashboard-card-body">
                    {reassignments.map((r) => (
                      <div key={r.id} style={{ padding: '12px 0', borderBottom: '1px solid var(--color-border)' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                          <strong>{r.requestCode} (Incident {r.incidentCode})</strong>
                          <span className="status-pill status-pill-info">{r.status}</span>
                        </div>
                        <div style={{ fontSize: 14, marginTop: 4 }}>
                          Original: {r.originalDriverName} ({r.originalAssignmentCode}) → Replacement: {r.proposedDriverName || 'Pending selection'} {r.proposedVehiclePlate ? `(${r.proposedVehiclePlate})` : ''}
                        </div>
                        {r.adminRemarks && <div className="muted" style={{ fontSize: 12, marginTop: 2 }}>Decision notes: {r.adminRemarks}</div>}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </>
        )}

        {tab === 'notifications' && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Updates</p>
                <h1>Notifications</h1>
                <p>Review dispatch assignments, route alerts, and status updates.</p>
              </div>
              <button className="button button-secondary" type="button" onClick={() => apiFetch('/api/notifications/read-all', { method: 'PATCH' }).then(loadAll)}>
                Mark all read
              </button>
            </div>
            <div className="content-card dashboard-card">
              <div className="card-header"><h2>Recent Notifications</h2></div>
              {notifications.length === 0 ? <p className="muted dashboard-card-empty">No notifications.</p> : (
                <div className="dashboard-card-body">
                  {notifications.map((n) => (
                    <div key={n.id} style={{ padding: '10px 0', borderBottom: '1px solid var(--color-border)', opacity: n.read ? 0.65 : 1 }}>
                      <strong>{n.title}</strong> · <span className="muted">{new Date(n.createdAt).toLocaleString()}</span>
                      <div>{n.message}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </>
        )}

        {tab === 'history' && (
          <>
            <div className="page-heading">
              <div>
                <p className="eyebrow">Log</p>
                <h1>Delivery History</h1>
                <p>Completed deliveries, on-time performance, and route activity.</p>
              </div>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              {perf && (
                <div className="kpi-grid" style={{ marginBottom: 0 }}>
                  <div className="content-card kpi-card"><div className="kpi-label">Completed</div><div className="kpi-value" style={{ color: '#16B979' }}>{perf.totalCompleted}</div></div>
                  <div className="content-card kpi-card"><div className="kpi-label">Failed / Exceptions</div><div className="kpi-value" style={{ color: '#E84654' }}>{perf.totalFailedOrExceptions}</div></div>
                  <div className="content-card kpi-card"><div className="kpi-label">On-Time Rate</div><div className="kpi-value">{perf.onTimeRatePercentage}%</div></div>
                  <div className="content-card kpi-card"><div className="kpi-label">Incidents Reported</div><div className="kpi-value">{perf.incidentsReported}</div></div>
                </div>
              )}
              <div className="content-card dashboard-card">
                <div className="card-header"><h2>Operational Delivery Event Log</h2></div>
                {history.length === 0 ? <p className="muted dashboard-card-empty">No delivery events yet.</p> : (
                  <div className="dashboard-card-body">
                    {history.map((ev) => (
                      <div key={ev.id} style={{ padding: 10, borderLeft: '3px solid var(--color-brand-500)', background: 'var(--color-surface-subtle)', borderRadius: 6 }}>
                        <strong>{ev.eventType}</strong> {ev.parcelTrackingNumber ? `(${ev.parcelTrackingNumber})` : ''} · <span className="muted">{new Date(ev.eventTime).toLocaleString()}</span>
                        <div style={{ fontSize: 13 }}>{ev.description}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </>
        )}

        {tab === 'profile' && <ProfilePage user={user} onUserUpdated={onUserUpdated} onNavigate={(s) => setTab(s as DriverTab)} />}
        {tab === 'settings' && <SettingsPage onBack={() => setTab('profile')} />}
      </div>

      {podTarget && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.5)', zIndex: 1000, display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 16 }}>
          <div className="content-card" style={{ width: '100%', maxWidth: 460, padding: 24 }}>
            <h3 style={{ marginTop: 0 }}>Digital Proof of Delivery — {podTarget.trackingNumber}</h3>
            <form onSubmit={handlePodSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div className="form-field">
                <label>Recipient Name *</label>
                <input className="input" required value={podRecipient} onChange={(e) => setPodRecipient(e.target.value)} />
              </div>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13 }}>
                <input type="checkbox" checked={podConfirmed} onChange={(e) => setPodConfirmed(e.target.checked)} />
                Recipient confirmed parcel handoff
              </label>
              <div className="form-field">
                <label>Delivery Remarks</label>
                <input className="input" value={podRemarks} onChange={(e) => setPodRemarks(e.target.value)} placeholder="Left at reception / signed" />
              </div>
              <div className="form-field">
                <label>Signature or Delivery Photo (optional, PNG/JPG/PDF)</label>
                <input type="file" accept=".png,.jpg,.jpeg,.pdf" onChange={(e) => setPodFile(e.target.files?.[0] || null)} />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
                <button type="button" className="button button-secondary" onClick={() => setPodTarget(null)}>Cancel</button>
                <button type="submit" className="button button-primary">Confirm Delivery</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </main>
  )
}
