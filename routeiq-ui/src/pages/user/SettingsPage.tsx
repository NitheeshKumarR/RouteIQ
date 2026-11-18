import { useState } from 'react'
import { FormMessage } from '../../components/auth/FormMessage'

type SettingsPageProps = {
  onBack: () => void
}

export function SettingsPage({ onBack }: SettingsPageProps) {
  const [notifications, setNotifications] = useState(true)
  const [saved, setSaved] = useState(false)

  const save = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaved(true)
  }

  return (
    <div className="dashboard-main page-content">
      <div className="page-heading">
        <div><p className="eyebrow">Account</p><h1>Settings</h1><p>Manage your basic RouteIQ account preferences.</p></div>
        <button className="button button-secondary" type="button" onClick={onBack}>Back to profile</button>
      </div>
      <form className="content-card settings-card" onSubmit={save}>
        <div className="card-header"><h2>Preferences</h2></div>
        <div className="settings-body">
          {saved && <FormMessage message="Your preferences were saved." tone="success" />}
          <label className="setting-row">
            <span><strong>Product updates</strong><small>Receive occasional updates about new RouteIQ features.</small></span>
            <input type="checkbox" checked={notifications} onChange={(event) => { setNotifications(event.target.checked); setSaved(false) }} />
          </label>
          <div className="deferred-setting"><strong>Password and security</strong><span>Available when the account service is connected.</span></div>
          <button className="button button-primary" type="submit">Save preferences</button>
        </div>
      </form>
    </div>
  )
}
