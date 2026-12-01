import { useEffect, useState } from 'react'
import { FormMessage } from '../../components/auth/FormMessage'
import { apiFetch, saveAuthUser } from '../../services/apiClient'
import type { User } from '../../types/user'

type ProfilePageProps = {
  user: User
  onUserUpdated?: (user: User) => void
  onNavigate?: (screen: string) => void
}

type DriverMe = {
  id: number
  licenseNumber: string
  licenseExpiryDate?: string
  licenseExpired: boolean
  licenseVerificationStatus: string
  licenseDocumentName?: string
  hasLicenseDocument: boolean
  phoneNumber?: string
  address?: string
  emergencyContact?: string
  availabilityStatus: string
  approvalStatus: string
  rejectionReason?: string
}

export function ProfilePage({ user, onUserUpdated, onNavigate }: ProfilePageProps) {
  const [displayName, setDisplayName] = useState(user.displayName || '')
  const [phoneNumber, setPhoneNumber] = useState(user.phoneNumber || '')
  const [address, setAddress] = useState(user.address || '')
  const [driverInfo, setDriverInfo] = useState<DriverMe | null>(null)
  const [licenseFile, setLicenseFile] = useState<File | null>(null)
  const [saving, setSaving] = useState(false)
  const [msg, setMsg] = useState('')
  const [err, setErr] = useState('')

  useEffect(() => {
    if (user.role === 'DRIVER') {
      apiFetch<DriverMe>('/api/drivers/me').then(setDriverInfo).catch(() => {})
    }
  }, [user.role])

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault()
    setMsg('')
    setErr('')
    setSaving(true)
    try {
      const updated = await apiFetch<User>('/api/users/me', {
        method: 'PUT',
        body: JSON.stringify({ displayName, phoneNumber, address }),
      })
      const merged = { ...user, ...updated, token: user.token }
      saveAuthUser(merged)
      onUserUpdated?.(merged)
      setMsg('Profile updated successfully.')
    } catch (e2) {
      setErr(e2 instanceof Error ? e2.message : 'Unable to update profile.')
    } finally {
      setSaving(false)
    }
  }

  const handleUploadDoc = async () => {
    if (!licenseFile) return
    setMsg('')
    setErr('')
    try {
      const fd = new FormData()
      fd.append('file', licenseFile)
      const updatedDriver = await apiFetch<DriverMe>('/api/drivers/me/document', {
        method: 'POST',
        body: fd,
      })
      setDriverInfo(updatedDriver)
      setLicenseFile(null)
      setMsg('Licence document uploaded for verification.')
    } catch (e2) {
      setErr(e2 instanceof Error ? e2.message : 'Upload failed.')
    }
  }

  return (
    <div className="dashboard-main page-content">
      <div className="page-heading">
        <div>
          <p className="eyebrow">Account</p>
          <h1>Your profile</h1>
          <p>Manage your RouteIQ identity and contact details.</p>
        </div>
        {onNavigate && (
          <button className="button button-secondary" type="button" onClick={() => onNavigate('settings')}>
            Security &amp; Password
          </button>
        )}
      </div>

      {err && <FormMessage message={err} />}
      {msg && <FormMessage message={msg} tone="success" />}

      <section className="profile-grid">
        <article className="content-card profile-summary">
          <div className="avatar">{(user.displayName || user.username).charAt(0).toUpperCase()}</div>
          <h2>{user.displayName || user.username}</h2>
          <p className="muted">@{user.username}</p>
          <span className={`status-pill ${user.accountStatus === 'ACTIVE' ? 'status-pill-success' : 'status-pill-info'}`}>
            {user.accountStatus || 'ACTIVE'}
          </span>
          <p className="muted" style={{ marginTop: 8 }}>{user.email}</p>
          <p className="muted">Role: <strong>{user.role}</strong></p>
        </article>

        <form className="content-card profile-details" onSubmit={handleSave}>
          <div className="card-header">
            <h2>Personal details</h2>
            <span className="status-pill status-pill-info">{user.role}</span>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12, paddingTop: 8 }}>
            <div className="form-field">
              <label htmlFor="prof-name">Display name</label>
              <input id="prof-name" className="input" value={displayName} onChange={(e) => setDisplayName(e.target.value)} />
            </div>
            <div className="form-field">
              <label htmlFor="prof-phone">Phone number</label>
              <input id="prof-phone" className="input" value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} />
            </div>
            <div className="form-field">
              <label htmlFor="prof-addr">Address</label>
              <input id="prof-addr" className="input" value={address} onChange={(e) => setAddress(e.target.value)} />
            </div>
            <button className="button button-primary" type="submit" disabled={saving}>
              {saving ? 'Saving...' : 'Save profile'}
            </button>
          </div>
        </form>
      </section>

      {driverInfo && (
        <section className="content-card" style={{ marginTop: 20, padding: 20 }}>
          <div className="card-header">
            <h2>Driver Licence &amp; Verification</h2>
            <span className={`status-pill ${driverInfo.approvalStatus === 'APPROVED' ? 'status-pill-success' : 'status-pill-info'}`}>
              {driverInfo.approvalStatus}
            </span>
          </div>
          <dl className="details-list" style={{ marginTop: 12 }}>
            <div><dt>Licence Number</dt><dd>{driverInfo.licenseNumber}</dd></div>
            <div><dt>Expiry Date</dt><dd>{driverInfo.licenseExpiryDate || 'Not set'} {driverInfo.licenseExpired ? '(EXPIRED)' : ''}</dd></div>
            <div><dt>Verification Status</dt><dd>{driverInfo.licenseVerificationStatus}</dd></div>
            <div><dt>Emergency Contact</dt><dd>{driverInfo.emergencyContact || 'Not set'}</dd></div>
          </dl>
          <div style={{ marginTop: 14, display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
            <input type="file" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setLicenseFile(e.target.files?.[0] || null)} />
            <button className="button button-secondary" type="button" disabled={!licenseFile} onClick={handleUploadDoc}>
              Upload Licence Document
            </button>
            {driverInfo.hasLicenseDocument && (
              <span className="muted">Uploaded: {driverInfo.licenseDocumentName}</span>
            )}
          </div>
        </section>
      )}
    </div>
  )
}
