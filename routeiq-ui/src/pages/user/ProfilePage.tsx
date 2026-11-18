import type { User } from '../../types/user'

type ProfilePageProps = {
  user: User
  onNavigate: (screen: 'settings' | 'admin' | 'profile') => void
}

export function ProfilePage({ user, onNavigate }: ProfilePageProps) {
  return (
    <div className="dashboard-main page-content">
      <div className="page-heading">
        <div>
          <p className="eyebrow">Account</p>
          <h1>Your profile</h1>
          <p>Keep your RouteIQ identity and contact information up to date.</p>
        </div>
        <button className="button button-secondary" type="button" onClick={() => onNavigate('settings')}>Account settings</button>
      </div>
      <section className="profile-grid">
        <article className="content-card profile-summary">
          <div className="avatar">{(user.displayName || user.username).charAt(0).toUpperCase()}</div>
          <h2>{user.displayName || user.username}</h2>
          <p className="muted">@{user.username}</p>
          <span className="status-pill status-pill-success">Active account</span>
        </article>
        <article className="content-card profile-details">
          <div className="card-header"><h2>Personal details</h2><span className="status-pill status-pill-info">Member</span></div>
          <dl className="details-list">
            <div><dt>Display name</dt><dd>{user.displayName || 'Not set'}</dd></div>
            <div><dt>Username</dt><dd>{user.username}</dd></div>
            <div><dt>Email</dt><dd>{user.email}</dd></div>
            <div><dt>Role</dt><dd>{user.role === 'ADMIN' ? 'Administrator' : 'RouteIQ member'}</dd></div>
          </dl>
        </article>
      </section>
    </div>
  )
}
