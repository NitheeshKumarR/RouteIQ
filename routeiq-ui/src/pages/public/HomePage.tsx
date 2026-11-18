type HomePageProps = {
  onSignIn: () => void
  onSignUp: () => void
}

const features = [
  {
    icon: 'cluster',
    title: 'Smart clustering',
    description: 'Group parcels by proximity for efficient, reliable deliveries.',
  },
  {
    icon: 'route',
    title: 'Route optimization',
    description: 'Find the shortest, smartest path for every stop.',
  },
  {
    icon: 'shield',
    title: 'Disruption handling',
    description: 'Reassign drivers quickly during breakdowns or delays.',
  },
  {
    icon: 'insight',
    title: 'Real-time insights',
    description: 'Track delivery performance with clear, live analytics.',
  },
  {
    icon: 'roles',
    title: 'Role-based access',
    description: 'Purpose-built experiences for admins, drivers, and users.',
  },
]

export function HomePage({ onSignIn, onSignUp }: HomePageProps) {
  const scrollToFeatures = () => {
    document.getElementById('routeiq-features')?.scrollIntoView({ behavior: 'smooth' })
  }

  return (
    <main className="home-page">
      <header className="home-header">
        <button className="home-brand" type="button" onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}>
          <span className="home-brand-mark" aria-hidden="true">
            <span className="home-brand-pin"></span>
          </span>
          <span>Route<span>IQ</span></span>
        </button>

        <nav className="home-nav" aria-label="Primary navigation">
          <button className="home-nav-link active" type="button" onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}>Home</button>
          <button className="home-nav-link" type="button" onClick={scrollToFeatures}>Features</button>
          <button className="home-nav-link" type="button" onClick={scrollToFeatures}>About</button>
          <button className="home-nav-link" type="button" onClick={scrollToFeatures}>Contact</button>
        </nav>

        <div className="home-header-actions">
          <button className="button home-button-secondary" type="button" onClick={onSignIn}>Sign In</button>
          <button className="button button-primary" type="button" onClick={onSignUp}>Sign Up</button>
        </div>
      </header>

      <section className="home-hero">
        <div className="home-hero-copy">
          <span className="home-pill">Smarter deliveries. Happier customers.</span>
          <h1>
            Route<span>IQ</span>
            <br />
            Last Mile Delivery Optimization
          </h1>
          <p>
            An intelligent logistics platform that clusters parcels, optimizes routes,
            and keeps every delivery moving with confidence.
          </p>
          <div className="home-hero-actions">
            <button className="button button-primary home-primary-action" type="button" onClick={onSignUp}>
              Get Started <span aria-hidden="true">→</span>
            </button>
            <button className="button home-button-secondary" type="button" onClick={scrollToFeatures}>
              Learn More
            </button>
          </div>
          <div className="home-proof" aria-label="RouteIQ highlights">
            <div><strong>24/7</strong><span>Live operations</span></div>
            <div><strong>3 roles</strong><span>Built for every team</span></div>
            <div><strong>One route</strong><span>Clearer deliveries</span></div>
          </div>
        </div>

        <div className="home-visual" aria-label="Route optimization illustration">
          <div className="map-card">
            <div className="map-grid"></div>
            <svg className="route-map" viewBox="0 0 620 430" role="img" aria-label="Map with an optimized delivery route">
              <path className="map-road map-road-one" d="M40 110 C140 82 188 138 260 112 S430 55 575 105" />
              <path className="map-road map-road-two" d="M80 350 C155 290 232 330 295 270 S430 230 535 300" />
              <path className="route-line-main" d="M104 302 L166 302 L196 222 L276 222 L318 132 L420 132 L472 232 L550 232" />
              <path className="route-line-glow" d="M104 302 L166 302 L196 222 L276 222 L318 132 L420 132 L472 232 L550 232" />
              <g className="map-pin pin-one"><circle cx="104" cy="302" r="13" /><path d="M104 293 l0 18 M95 302 l18 0" /></g>
              <g className="map-pin pin-two"><circle cx="196" cy="222" r="13" /><path d="M196 213 l0 18 M187 222 l18 0" /></g>
              <g className="map-pin pin-three"><circle cx="318" cy="132" r="13" /><path d="M318 123 l0 18 M309 132 l18 0" /></g>
              <g className="map-pin pin-four"><circle cx="472" cy="232" r="13" /><path d="M472 223 l0 18 M463 232 l18 0" /></g>
              <g className="map-pin pin-five"><circle cx="550" cy="232" r="13" /><path d="M550 223 l0 18 M541 232 l18 0" /></g>
            </svg>
            <div className="delivery-truck" aria-hidden="true">
              <span className="truck-box"><span className="truck-logo">R</span></span>
              <span className="truck-cab"></span>
              <span className="truck-wheel truck-wheel-one"></span>
              <span className="truck-wheel truck-wheel-two"></span>
            </div>
          </div>
          <div className="floating-status floating-status-top">
            <span className="floating-status-icon">✓</span>
            <span><strong>12 stops</strong><small>Route optimized</small></span>
          </div>
          <div className="floating-status floating-status-bottom">
            <span className="live-dot"></span>
            <span><strong>Live delivery</strong><small>On schedule</small></span>
          </div>
        </div>
      </section>

      <section className="home-features" id="routeiq-features">
        <div className="home-section-heading">
          <span></span>
          <h2>Powerful Features for Efficient Last-Mile Delivery</h2>
          <span></span>
        </div>
        <div className="home-feature-grid">
          {features.map((feature) => (
            <article className="home-feature-card" key={feature.title}>
              <span className={`feature-icon feature-icon-${feature.icon}`} aria-hidden="true">
                {feature.icon === 'cluster' && '✣'}
                {feature.icon === 'route' && '⌁'}
                {feature.icon === 'shield' && '✓'}
                {feature.icon === 'insight' && '▥'}
                {feature.icon === 'roles' && '♙'}
              </span>
              <h3>{feature.title}</h3>
              <p>{feature.description}</p>
            </article>
          ))}
        </div>
      </section>
    </main>
  )
}
