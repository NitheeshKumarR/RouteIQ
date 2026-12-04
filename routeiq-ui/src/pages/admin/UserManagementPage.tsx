import { useCallback, useEffect, useState } from 'react'
import { apiFetch } from '../../services/apiClient'
import type { User } from '../../types/user'

type UserStats = {
  totalUsers: number
  totalCustomers: number
  totalDrivers: number
  activeAccounts: number
  suspendedAccounts: number
  pendingDrivers: number
  approvedDrivers: number
  rejectedDrivers: number
}

type PageResponse<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
}

export function UserManagementPage({ currentUser }: { currentUser?: User }) {
  const [users, setUsers] = useState<User[]>([])
  const [stats, setStats] = useState<UserStats | null>(null)
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(1)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionMsg, setActionMsg] = useState('')

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const params = new URLSearchParams({ page: String(page), size: '15' })
      if (roleFilter !== 'ALL') params.set('role', roleFilter)
      if (statusFilter !== 'ALL') params.set('status', statusFilter)
      if (search.trim()) params.set('search', search.trim())
      const [pageData, statsData] = await Promise.all([
        apiFetch<PageResponse<User>>(`/api/users?${params.toString()}`),
        apiFetch<UserStats>('/api/users/statistics'),
      ])
      setUsers(pageData.content || [])
      setTotalPages(Math.max(1, pageData.totalPages || 1))
      setStats(statsData)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load users.')
    } finally {
      setLoading(false)
    }
  }, [page, roleFilter, statusFilter, search])

  useEffect(() => { void load() }, [load])

  const handleToggleStatus = async (u: User) => {
    const nextStatus = u.accountStatus === 'SUSPENDED' ? 'ACTIVE' : 'SUSPENDED'
    const reason = window.prompt(
      `${nextStatus === 'SUSPENDED' ? 'Suspend' : 'Reactivate'} @${u.username}? Optional reason:`,
      nextStatus === 'SUSPENDED' ? 'Administrative suspension' : 'Reactivated by admin'
    )
    if (reason === null) return
    setActionMsg('')
    setError('')
    try {
      await apiFetch(`/api/users/${u.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: nextStatus, reason }),
      })
      setActionMsg(`User @${u.username} updated to ${nextStatus}.`)
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Status update failed.')
    }
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {stats && (
        <div className="kpi-grid" style={{ marginBottom: 0 }}>
          {[
            ['Total Users', stats.totalUsers, '#1769E8'],
            ['Customers', stats.totalCustomers, '#16B979'],
            ['Drivers', stats.totalDrivers, '#7354E8'],
            ['Pending Drivers', stats.pendingDrivers, '#F59A18'],
            ['Suspended', stats.suspendedAccounts, '#E84654'],
          ].map(([label, val, color]) => (
            <div key={String(label)} className="content-card kpi-card">
              <div className="kpi-label">{label}</div>
              <div className="kpi-value" style={{ color: String(color) }}>{val}</div>
            </div>
          ))}
        </div>
      )}

      {error && <div className="dispatch-card" style={{ padding: 12, color: '#B72B3D', background: 'var(--color-danger-soft)' }}>{error}</div>}
      {actionMsg && <div className="dispatch-card" style={{ padding: 12, color: '#087A51', background: 'var(--color-success-soft)' }}>{actionMsg}</div>}

      <div className="dispatch-card" style={{ padding: 16, display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
        <input
          className="input"
          style={{ maxWidth: 260 }}
          placeholder="Search name, username, email..."
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0) }}
        />
        <select className="dispatch-region-select" value={roleFilter} onChange={(e) => { setRoleFilter(e.target.value); setPage(0) }}>
          <option value="ALL">All Roles</option>
          <option value="CUSTOMER">Customer</option>
          <option value="DRIVER">Driver</option>
          <option value="ADMIN">Admin</option>
        </select>
        <select className="dispatch-region-select" value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0) }}>
          <option value="ALL">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="PENDING_APPROVAL">Pending Approval</option>
          <option value="REJECTED">Rejected</option>
          <option value="SUSPENDED">Suspended</option>
        </select>
      </div>

      <div className="dispatch-card" style={{ padding: 0, overflowX: 'auto' }}>
        <table className="dispatch-activity-table">
          <thead>
            <tr>
              <th>User</th>
              <th>Email</th>
              <th>Role</th>
              <th>Account Status</th>
              <th>Driver Approval</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan={6} style={{ textAlign: 'center', padding: 24 }}>Loading users...</td></tr>
            ) : users.length === 0 ? (
              <tr><td colSpan={6} style={{ textAlign: 'center', padding: 24, color: 'var(--color-text-muted)' }}>No matching users found.</td></tr>
            ) : users.map((u) => (
              <tr key={u.id}>
                <td>
                  <strong>{u.displayName || u.username}</strong>
                  <div style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>@{u.username}</div>
                </td>
                <td>{u.email}</td>
                <td><span style={{ fontWeight: 700 }}>{u.role}</span></td>
                <td>
                  <span className={`status-pill ${u.accountStatus === 'ACTIVE' ? 'status-pill-success' : u.accountStatus === 'SUSPENDED' ? 'status-pill-danger' : 'status-pill-warning'}`}>
                    {u.accountStatus || 'ACTIVE'}
                  </span>
                </td>
                <td>{u.driverApprovalStatus || '—'}</td>
                <td>
                  {u.role !== 'ADMIN' && u.username !== currentUser?.username && (
                    <button
                      type="button"
                      className="dispatch-btn"
                      style={{
                        padding: '5px 10px', fontSize: 12, minHeight: 32,
                        background: u.accountStatus === 'SUSPENDED' ? 'var(--color-success-soft)' : 'var(--color-danger-soft)',
                        color: u.accountStatus === 'SUSPENDED' ? '#087A51' : '#B72B3D',
                        border: '1px solid currentColor',
                      }}
                      onClick={() => handleToggleStatus(u)}
                    >
                      {u.accountStatus === 'SUSPENDED' ? 'Reactivate' : 'Suspend'}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>Page {page + 1} of {totalPages}</span>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="button button-secondary" type="button" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Previous</button>
          <button className="button button-secondary" type="button" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>Next</button>
        </div>
      </div>
    </div>
  )
}
