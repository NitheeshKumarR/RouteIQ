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
  const [form, setForm] = useState({ username: '', email: '', displayName: '', password: '', confirmPassword: '' })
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
      setError('Complete all required fields.')
      return
    }
    if (form.password.length < 8) {
      setError('Password must be at least 8 characters.')
      return
    }
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    setLoading(true)
    try {
      await signup({ ...form, accountType })
      setSuccess('Account created. You can now sign in.')
      window.setTimeout(onSignupComplete, 700)
    } catch (signupError) {
      setError(signupError instanceof Error ? signupError.message : 'Unable to create your account.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout
      title="Create your account"
      subtitle={`Create your ${accountType} account with the essentials.`}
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
            <label htmlFor="signup-name">Display name <span>(optional)</span></label>
            <input id="signup-name" className="input" value={form.displayName} onChange={(event) => update('displayName', event.target.value)} />
          </div>
          <div className="form-field">
            <label htmlFor="signup-username">Username</label>
            <input id="signup-username" className="input" value={form.username} autoComplete="username" onChange={(event) => update('username', event.target.value)} />
          </div>
        </div>
        <div className="form-field">
          <label htmlFor="signup-email">Email address</label>
          <input id="signup-email" className="input" type="email" value={form.email} autoComplete="email" onChange={(event) => update('email', event.target.value)} />
        </div>
        <PasswordField id="signup-password" label="Password" value={form.password} autoComplete="new-password" onChange={(value) => update('password', value)} />
        <PasswordField id="signup-confirm-password" label="Confirm password" value={form.confirmPassword} autoComplete="new-password" onChange={(value) => update('confirmPassword', value)} />
        <button className="button button-primary auth-submit" type="submit" disabled={loading || Boolean(success)}>
          {loading ? 'Creating account...' : 'Create account'}
        </button>
      </form>
    </AuthLayout>
  )
}
