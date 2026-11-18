import type { User } from '../../types/user'

type UserManagementPageProps = {
  currentUser: User
}

const sampleUsers: User[] = [
  { id: 2, username: 'maya', email: 'maya@routeiq.com', displayName: 'Maya Chen', role: 'USER' },
  { id: 3, username: 'alex', email: 'alex@routeiq.com', displayName: 'Alex Morgan', role: 'USER' },
]

export function UserManagementPage({ currentUser }: UserManagementPageProps) {
  const users = [currentUser, ...sampleUsers]

  return (
    <div className="dashboard-main page-content">
      <div className="page-heading"><div><p className="eyebrow">Administration</p><h1>User management</h1><p>Review the people who have access to RouteIQ.</p></div><span className="status-pill status-pill-info">Basic view</span></div>
      <section className="content-card user-table-card">
        <div className="card-header"><h2>All users</h2><span className="muted">{users.length} accounts</span></div>
        <div className="user-table-wrap">
          <table className="user-table">
            <thead><tr><th>User</th><th>Email</th><th>Role</th><th>Status</th></tr></thead>
            <tbody>{users.map((user) => <tr key={user.id}><td><strong>{user.displayName || user.username}</strong><span>@{user.username}</span></td><td>{user.email}</td><td>{user.role}</td><td><span className="status-pill status-pill-success">Active</span></td></tr>)}</tbody>
          </table>
        </div>
        <p className="table-note">Editing, invitations, and bulk actions will be connected in a later phase.</p>
      </section>
    </div>
  )
}
