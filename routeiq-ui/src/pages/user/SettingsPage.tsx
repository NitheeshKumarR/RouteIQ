import { useState } from 'react'
import { FormMessage } from '../../components/auth/FormMessage'
import { PasswordField } from '../../components/auth/PasswordField'
import { apiFetch } from '../../services/apiClient'

type SettingsPageProps = {
  onBack?: () => void
}

export function SettingsPage({ onBack }: SettingsPageProps) {
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [saving, setSaving] = useState(false)
  const [saved, setSaved] = useState('')
  const [error, setError] = useState('')

  const handlePasswordChange = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaved('')
    setError('')
    if (!currentPassword || !newPassword) {
      setError('Please enter both your current password and a new password.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('New passwords do not match.')
      return
    }
    setSaving(true)
    try {
      const res = await apiFetch<{ message: string }>('/api/users/me/password', {
        method: 'PATCH',
        body: JSON.stringify({ currentPassword, newPassword }),
      })
      setSaved(res.message || 'Password updated successfully.')
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not change password.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="dashboard-main page-content">
      <div className="page-heading">
        <div>
          <p className="eyebrow">Account</p>
          <h1>Security &amp; Settings</h1>
          <p>Update your RouteIQ password and security settings.</p>
        </div>
        {onBack && <button className="button button-secondary" type="button" onClick={onBack}>Back to profile</button>}
      </div>
      <form className="content-card settings-card" onSubmit={handlePasswordChange}>
        <div className="card-header"><h2>Change password</h2></div>
        <div className="settings-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          {error && <FormMessage message={error} />}
          {saved && <FormMessage message={saved} tone="success" />}
          <PasswordField id="cur-pw" label="Current password" value={currentPassword} autoComplete="current-password" onChange={setCurrentPassword} />
          <PasswordField id="new-pw" label="New password (8+ chars, upper, lower, digit)" value={newPassword} autoComplete="new-password" onChange={setNewPassword} />
          <PasswordField id="conf-pw" label="Confirm new password" value={confirmPassword} autoComplete="new-password" onChange={setConfirmPassword} />
          <button className="button button-primary" type="submit" disabled={saving}>
            {saving ? 'Updating password...' : 'Update password'}
          </button>
        </div>
      </form>
    </div>
  )
}
