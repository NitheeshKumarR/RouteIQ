import type { ReactNode } from 'react'

type AuthLayoutProps = {
  title: string
  subtitle: string
  alternateAction: ReactNode
  children: ReactNode
}

export function AuthLayout({ title, subtitle, alternateAction, children }: AuthLayoutProps) {
  return (
    <main className="auth-page page-shell">
      <section className="auth-brand-panel" aria-label="RouteIQ introduction">
        <div className="brand-mark" aria-hidden="true">
          <span>R</span>
        </div>
        <div className="brand-copy">
          <p className="eyebrow">Logistics, simplified</p>
          <h1>Move every delivery forward.</h1>
          <p>
            RouteIQ brings your team, routes, and delivery operations together in one clear view.
          </p>
        </div>
        <div className="brand-route" aria-hidden="true">
          <span className="route-point route-point-start"></span>
          <span className="route-line"></span>
          <span className="route-point route-point-end"></span>
        </div>
        <div className="brand-footer">
          <span className="brand-footer-dot"></span>
          <span>Reliable routing for every role</span>
        </div>
      </section>
      <section className="auth-form-panel">
        <div className="auth-card content-card">
          <div className="auth-card-header">
            <span className="brand-wordmark">Route<span>IQ</span></span>
            <p className="auth-alternate">{alternateAction}</p>
          </div>
          <div className="auth-heading">
            <p className="eyebrow">Welcome</p>
            <h2>{title}</h2>
            <p>{subtitle}</p>
          </div>
          {children}
        </div>
      </section>
    </main>
  )
}
