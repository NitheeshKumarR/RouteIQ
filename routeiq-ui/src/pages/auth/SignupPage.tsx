import { useState } from 'react'
import { AuthLayout } from '../../components/auth/AuthLayout'
import { FormMessage } from '../../components/auth/FormMessage'
import { PasswordField } from '../../components/auth/PasswordField'
import { RoleTabs } from '../../components/auth/RoleTabs'
import { signup } from '../../services/authApi'
import type { AccountType } from '../../types/user'

type SignupPageProps = {
  onSignupComplete: () => void
  onLogin: () => void
  accountType: Exclude<AccountType, 'admin'>
  onAccountTypeChange: (accountType: AccountType) => void
}

export function SignupPage({ onSignupComplete, onLogin, accountType, onAccountTypeChange }: SignupPageProps) {
  const [form, setForm] = useState({
    username: '',
    email: '',
    displayName: '',
    password: '',
    confirmPassword: '',
    phoneNumber: '',
    address: '',
    licenseNumber: '',
    licenseExpiryDate: '',
    emergencyContact: '',
  })
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)

  const update = (field: keyof typeof form, value: string) => {
    setForm((current) => ({ ...current, [field]: value }))
  }

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    setSuccess('')
    if (!form.username.trim() || !form.email.trim() || !form.password) {
      setError('Complete all required account fields.')
      return
    }
    if (form.password.length < 8 || !/[A-Z]/.test(form.password) || !/[a-z]/.test(form.password) || !/[0-9]/.test(form.password)) {
      setError('Password must be at least 8 characters and include uppercase, lowercase, and a number.')
      return
    }
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    if (accountType === 'driver' && !form.licenseNumber.trim()) {
      setError('Driving licence number is required for driver registration.')
      return
    }

    setLoading(true)
    try {
      await signup({ ...form, accountType })
      setSuccess(
        accountType === 'driver'
          ? 'Driver application submitted! Your account is PENDING_APPROVAL until an administrator reviews your licence.'
          : 'Customer account created! You can now sign in.'
      )
      window.setTimeout(onSignupComplete, 1400)
    } catch (signupError) {
      setError(signupError instanceof Error ? signupError.message : 'Unable to create your account.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout
      title="Create your account"
      subtitle={`Create your ${accountType === 'user' ? 'customer' : 'driver'} account.`}
      alternateAction={<>Already registered? <button className="text-button" type="button" onClick={onLogin}>Sign in</button></>}
    >
      <form className="auth-form" onSubmit={submit} noValidate>
        <RoleTabs
          activeRole={accountType}
          hideAdmin
          onChange={(role) => {
            onAccountTypeChange(role)
          }}
        />
        {error && <FormMessage message={error} />}
        {success && <FormMessage message={success} tone="success" />}
        <div className="form-grid">
          <div className="form-field">
            <label htmlFor="signup-name">Full / Display name</label>
            <input id="signup-name" className="input" value={form.displayName} onChange={(event) => update('displayName', event.target.value)} />
          </div>
          <div className="form-field">
            <label htmlFor="signup-username">Username</label>
            <input id="signup-username" className="input" value={form.username} autoComplete="username" onChange={(event) => update('username', event.target.value)} />
          </div>
        </div>
        <div className="form-grid">
          <div className="form-field">
            <label htmlFor="signup-email">Email address</label>
            <input id="signup-email" className="input" type="email" value={form.email} autoComplete="email" onChange={(event) => update('email', event.target.value)} />
          </div>
          <div className="form-field">
            <label htmlFor="signup-phone">Phone number</label>
            <input id="signup-phone" className="input" type="tel" value={form.phoneNumber} onChange={(event) => update('phoneNumber', event.target.value)} />
          </div>
        </div>

        {accountType === 'driver' && (
          <>
            <div className="form-grid">
              <div className="form-field">
                <label htmlFor="signup-license">Driving licence number *</label>
                <input id="signup-license" className="input" value={form.licenseNumber} placeholder="TN-01-20200012345" onChange={(event) => update('licenseNumber', event.target.value)} />
              </div>
              <div className="form-field">
                <label htmlFor="signup-license-exp">Licence expiry date</label>
                <input id="signup-license-exp" className="input" type="date" value={form.licenseExpiryDate} onChange={(event) => update('licenseExpiryDate', event.target.value)} />
              </div>
            </div>
            <div className="form-grid">
              <div className="form-field">
                <label htmlFor="signup-address">Address</label>
                <input id="signup-address" className="input" value={form.address} onChange={(event) => update('address', event.target.value)} />
              </div>
              <div className="form-field">
                <label htmlFor="signup-emergency">Emergency contact</label>
                <input id="signup-emergency" className="input" value={form.emergencyContact} onChange={(event) => update('emergencyContact', event.target.value)} />
              </div>
            </div>
          </>
        )}

        <PasswordField id="signup-password" label="Password (8+ chars, upper, lower, digit)" value={form.password} autoComplete="new-password" onChange={(value) => update('password', value)} />
        <PasswordField id="signup-confirm-password" label="Confirm password" value={form.confirmPassword} autoComplete="new-password" onChange={(value) => update('confirmPassword', value)} />
        <button className="button button-primary auth-submit" type="submit" disabled={loading || Boolean(success)}>
          {loading ? 'Creating account...' : accountType === 'driver' ? 'Submit driver application' : 'Create account'}
        </button>
      </form>
    </AuthLayout>
  )
}
