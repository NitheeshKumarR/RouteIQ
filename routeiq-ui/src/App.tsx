import './App.css'

type IconName =
  | 'box'
  | 'check'
  | 'clock'
  | 'star'
  | 'grid'
  | 'deliveries'
  | 'route'
  | 'warning'
  | 'settings'
  | 'logout'
  | 'truck'
  | 'pin'
  | 'activity'
  | 'chart'
  | 'user'
  | 'car'

function Icon({ name, size = 20 }: { name: IconName; size?: number }) {
  const paths: Record<IconName, React.ReactNode> = {
    box: <><path d="M3 7.2 12 12l9-4.8M12 12v9" /><path d="m3 7.2 9-4.7 9 4.7v9.6l-9 4.7-9-4.7Z" /></>,
    check: <><circle cx="12" cy="12" r="9" /><path d="m8 12 2.5 2.5L16.5 8" /></>,
    clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3.5 2" /></>,
    star: <path d="m12 2.8 2.8 5.7 6.3.9-4.6 4.4 1.1 6.3-5.6-3-5.6 3 1.1-6.3-4.6-4.4 6.3-.9Z" />,
    grid: <><rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" /><rect x="3" y="14" width="7" height="7" rx="1" /><rect x="14" y="14" width="7" height="7" rx="1" /></>,
    deliveries: <><path d="M4 6h16M4 12h16M4 18h16" /><circle cx="7" cy="6" r="1" /><circle cx="7" cy="12" r="1" /><circle cx="7" cy="18" r="1" /></>,
    route: <><path d="M5 5h9a4 4 0 0 1 0 8H8a3 3 0 0 0 0 6h11" /><circle cx="5" cy="5" r="2" /><circle cx="19" cy="19" r="2" /></>,
    warning: <><path d="M10.3 3.7 2.8 18a2 2 0 0 0 1.8 3h14.8a2 2 0 0 0 1.8-3L13.7 3.7a2 2 0 0 0-3.4 0Z" /><path d="M12 9v4M12 17h.01" /></>,
    settings: <><circle cx="12" cy="12" r="3" /><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-1.8 1.8-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V20h-2.6v-.1a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1L7.6 17l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H6v-2.6h.5a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.9L7.6 8l1.8-1.8.1.1a1.7 1.7 0 0 0 1.9.3 1.7 1.7 0 0 0 1-1.5V5H15v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1L19.8 8l-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.5 1h.1v2.6h-.1a1.7 1.7 0 0 0-1.5 1.4Z" /></>,
    logout: <><path d="M10 4H5a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h5M14 8l4 4-4 4M18 12H9" /></>,
    truck: <><path d="M3 6h11v10H3ZM14 10h4l3 3v3h-7Z" /><circle cx="7" cy="18" r="2" /><circle cx="18" cy="18" r="2" /></>,
    pin: <><path d="M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0Z" /><circle cx="12" cy="10" r="2.5" /></>,
    activity: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
    chart: <><path d="M5 20V11M12 20V6M19 20V3" /></>,
    user: <><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></>,
    car: <><path d="M5 17h14l-1.5-6h-11Z" /><path d="M7 11l1.5-4h7l1.5 4M6 17v2M18 17v2" /><circle cx="8" cy="17" r="1.5" /><circle cx="16" cy="17" r="1.5" /></>,
  }

  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {paths[name]}
    </svg>
  )
}

const navItems: { label: string; icon: IconName; active?: boolean }[] = [
  { label: 'Dashboard', icon: 'grid', active: true },
  { label: 'My Deliveries', icon: 'deliveries' },
  { label: 'Route Details', icon: 'pin' },
  { label: 'Report Disruption', icon: 'warning' },
  { label: 'Profile / Settings', icon: 'settings' },
]

function App() {
  return (
    <div className="page-shell dashboard-shell">
      <aside className="dashboard-sidebar driver-sidebar">
        <div className="brand">
          <span className="brand-mark"><Icon name="box" size={25} /></span>
          <span>RouteIQ</span>
        </div>

        <nav className="driver-nav" aria-label="Driver navigation">
          {navItems.map((item) => (
            <a key={item.label} className={`nav-item ${item.active ? 'active' : ''}`} href="#">
              <Icon name={item.icon} size={20} />
              <span>{item.label}</span>
            </a>
          ))}
        </nav>

        <button className="logout-button" type="button">
          <Icon name="logout" size={20} />
          <span>Logout</span>
        </button>
      </aside>

      <main className="dashboard-main driver-main">
        <header className="driver-header">
          <div>
            <h1>Driver Dashboard</h1>
            <p>Manage your deliveries and stay on track</p>
          </div>
          <div className="driver-header-actions">
            <span className="online-status"><i />Online</span>
            <span className="vehicle-id"><Icon name="car" size={23} />TN 09 AB 1234</span>
            <button className="driver-profile" type="button">
              <span className="profile-avatar"><Icon name="user" size={23} /></span>
              <span>Ramesh Kumar</span>
              <span className="chevron">⌄</span>
            </button>
          </div>
        </header>

        <section className="stat-grid" aria-label="Delivery summary">
          <article className="content-card stat-card">
            <span className="icon-badge"><Icon name="box" size={27} /></span>
            <div><strong>My Deliveries</strong><b>—</b></div>
          </article>
          <article className="content-card stat-card">
            <span className="icon-badge icon-badge-success"><Icon name="check" size={27} /></span>
            <div><strong>Completed</strong><b>—</b></div>
          </article>
          <article className="content-card stat-card">
            <span className="icon-badge icon-badge-info"><Icon name="clock" size={27} /></span>
            <div><strong>In Progress</strong><b>—</b></div>
          </article>
          <article className="content-card stat-card">
            <span className="icon-badge icon-badge-warning"><Icon name="star" size={27} /></span>
            <div><strong>Rating</strong><b>—</b></div>
          </article>
        </section>

        <section className="assignment-grid">
          <article className="content-card assignments-card">
            <header className="card-header">
              <h2><Icon name="deliveries" size={21} />Current Assignments</h2>
              <a href="#">View All <span>→</span></a>
            </header>
            <div className="empty-state">
              <span className="empty-box"><Icon name="box" size={58} /></span>
              <strong>No active deliveries</strong>
              <p>You'll see your assignments here when available.</p>
            </div>
          </article>

          <article className="content-card route-card">
            <header className="card-header">
              <h2><Icon name="pin" size={21} />Today's Route</h2>
            </header>
            <div className="empty-state route-empty">
              <span className="route-pin"><Icon name="pin" size={50} /></span>
              <p>No route available yet</p>
            </div>
          </article>
        </section>

        <section className="bottom-grid">
          <article className="content-card activity-card">
            <header className="card-header"><h2><Icon name="activity" size={21} />Recent Activity</h2></header>
            <div className="small-empty-state">
              <Icon name="clock" size={52} />
              <p>No recent activity</p>
            </div>
          </article>

          <article className="content-card performance-card">
            <header className="card-header">
              <h2><Icon name="chart" size={21} />Your Performance</h2>
              <button className="period-button" type="button">This Month <span>⌄</span></button>
            </header>
            <div className="small-empty-state">
              <div className="performance-bars" aria-hidden="true">
                <i /><i /><i /><i /><i />
              </div>
              <p>Performance data will appear here</p>
            </div>
          </article>

          <article className="content-card disruption-card">
            <div className="disruption-copy">
              <h2><span className="disruption-icon"><Icon name="warning" size={22} /></span>Report a Disruption</h2>
              <p>Facing an issue? Let us know.</p>
              <button className="button button-primary report-button" type="button">
                <Icon name="activity" size={17} />Report Now
              </button>
            </div>
            <div className="disruption-illustration" aria-hidden="true">
              <span className="truck-art"><Icon name="truck" size={84} /></span>
            </div>
          </article>
        </section>
      </main>
    </div>
  )
}

export default App
