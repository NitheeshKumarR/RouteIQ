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
      <div className="dispatch-card" style={{ padding: '18px 22px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0, fontSize: '1.25rem', fontWeight: 700, color: '#0F172A' }}>User Account Management</h2>
          <p style={{ margin: '4px 0 0 0', fontSize: '0.85rem', color: '#64748B' }}>
            Manage customers, drivers, approvals, and account suspension status.
          </p>
        </div>
        {stats && (
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', fontSize: '12px', fontWeight: 700 }}>
            <span style={{ padding: '5px 10px', borderRadius: 8, background: '#EFF6FF', color: '#1D4ED8' }}>Users: {stats.totalUsers}</span>
            <span style={{ padding: '5px 10px', borderRadius: 8, background: '#ECFDF5', color: '#047857' }}>Customers: {stats.totalCustomers}</span>
            <span style={{ padding: '5px 10px', borderRadius: 8, background: '#F3E8FF', color: '#6D28D9' }}>Drivers: {stats.totalDrivers}</span>
            <span style={{ padding: '5px 10px', borderRadius: 8, background: '#FEF3C7', color: '#B45309' }}>Pending Drivers: {stats.pendingDrivers}</span>
            <span style={{ padding: '5px 10px', borderRadius: 8, background: '#FEE2E2', color: '#B91C1C' }}>Suspended: {stats.suspendedAccounts}</span>
          </div>
        )}
      </div>

      {error && <div className="dispatch-card" style={{ padding: 12, color: '#B91C1C', background: '#FEF2F2' }}>{error}</div>}
      {actionMsg && <div className="dispatch-card" style={{ padding: 12, color: '#065F46', background: '#ECFDF5' }}>{actionMsg}</div>}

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
              <tr><td colSpan={6} style={{ textAlign: 'center', padding: 24, color: '#64748B' }}>No matching users found.</td></tr>
            ) : users.map((u) => (
              <tr key={u.id}>
                <td>
                  <strong>{u.displayName || u.username}</strong>
                  <div style={{ fontSize: 12, color: '#64748B' }}>@{u.username}</div>
                </td>
                <td>{u.email}</td>
                <td><span style={{ fontWeight: 700 }}>{u.role}</span></td>
                <td>
                  <span style={{
                    padding: '3px 8px', borderRadius: 6, fontSize: 11, fontWeight: 700,
                    background: u.accountStatus === 'ACTIVE' ? '#D1FAE5' : u.accountStatus === 'SUSPENDED' ? '#FEE2E2' : '#FEF3C7',
                    color: u.accountStatus === 'ACTIVE' ? '#065F46' : u.accountStatus === 'SUSPENDED' ? '#991B1B' : '#92400E',
                  }}>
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
                        padding: '5px 10px', fontSize: 12,
                        background: u.accountStatus === 'SUSPENDED' ? '#ECFDF5' : '#FEF2F2',
                        color: u.accountStatus === 'SUSPENDED' ? '#065F46' : '#B91C1C',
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
        <span style={{ fontSize: 12, color: '#64748B' }}>Page {page + 1} of {totalPages}</span>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="button button-secondary" type="button" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Previous</button>
          <button className="button button-secondary" type="button" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>Next</button>
        </div>
      </div>
    </div>
  )
}
