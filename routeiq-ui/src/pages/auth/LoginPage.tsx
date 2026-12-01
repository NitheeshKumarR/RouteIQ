import { useState } from 'react'
import { AuthLayout } from '../../components/auth/AuthLayout'
import { FormMessage } from '../../components/auth/FormMessage'
import { PasswordField } from '../../components/auth/PasswordField'
import { RoleTabs } from '../../components/auth/RoleTabs'
import { forgotPassword, getGoogleOAuthUrl, login, resetPassword } from '../../services/authApi'
import type { AccountType, User } from '../../types/user'

type LoginPageProps = {
  onAuthenticated: (user: User) => void
  onSignup: () => void
  accountType: AccountType
  onAccountTypeChange: (accountType: AccountType) => void
}

export function LoginPage({ onAuthenticated, onSignup, accountType, onAccountTypeChange }: LoginPageProps) {
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const [loading, setLoading] = useState(false)
  const [showReset, setShowReset] = useState(false)
  const [resetEmail, setResetEmail] = useState('')
  const [resetToken, setResetToken] = useState('')
  const [newPassword, setNewPassword] = useState('')

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    setInfo('')
    if (!identifier.trim() || !password) {
      setError('Enter your username/email and password to continue.')
      return
    }

    setLoading(true)
    try {
      onAuthenticated(await login({ identifier, password, accountType }))
    } catch (loginError) {
      setError(loginError instanceof Error ? loginError.message : 'Unable to sign in.')
    } finally {
      setLoading(false)
    }
  }

  const handleGoogleSignIn = async () => {
    setError('')
    setInfo('')
    try {
      const redirectUri = `${window.location.origin}/oauth/google/callback`
      const res = await getGoogleOAuthUrl(redirectUri)
      if (!res.configured || !res.authUrl) {
        setError(res.message || 'Google OAuth is not configured on this server.')
        return
      }
      window.location.href = res.authUrl
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to start Google Sign-In.')
    }
  }

  const handleRequestReset = async () => {
    setError('')
    setInfo('')
    if (!resetEmail.trim()) {
      setError('Enter your account email to request a password reset.')
      return
    }
    try {
      const res = await forgotPassword(resetEmail.trim())
      setInfo(res.message)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Password reset request failed.')
    }
  }

  const handleConfirmReset = async () => {
    setError('')
    setInfo('')
    if (!resetToken.trim() || !newPassword) {
      setError('Enter your reset token and new password.')
      return
    }
    try {
      const res = await resetPassword(resetToken.trim(), newPassword)
      setInfo(res.message)
      setShowReset(false)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to reset password.')
    }
  }

  return (
    <AuthLayout
      title="Sign in to your account"
      subtitle={`Use your ${accountType === 'user' ? 'customer' : accountType} credentials to continue.`}
      alternateAction={accountType === 'admin'
        ? <>Admin access is provisioned by RouteIQ.</>
        : <>New here? <button className="text-button" type="button" onClick={onSignup}>Create an account</button></>}
    >
      <form className="auth-form" onSubmit={submit} noValidate>
        <RoleTabs activeRole={accountType} onChange={onAccountTypeChange} />
        {error && <FormMessage message={error} />}
        {info && <FormMessage message={info} tone="success" />}

        {!showReset ? (
          <>
            <div className="form-field">
              <label htmlFor="login-identifier">Email or username</label>
              <input
                id="login-identifier"
                className="input"
                type="text"
                value={identifier}
                autoComplete="username"
                placeholder={accountType === 'admin' ? 'admin@routeiq.com' : 'you@routeiq.com'}
                onChange={(event) => setIdentifier(event.target.value)}
              />
            </div>
            <PasswordField
              id="login-password"
              label="Password"
              value={password}
              autoComplete="current-password"
              onChange={setPassword}
            />
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <button className="text-button" type="button" onClick={() => setShowReset(true)} style={{ fontSize: '0.85rem' }}>
                Forgot password?
              </button>
            </div>
            <button className="button button-primary auth-submit" type="submit" disabled={loading}>
              {loading ? 'Signing in...' : 'Sign in'}
            </button>
            {accountType !== 'admin' && (
              <button
                className="button button-secondary auth-submit"
                type="button"
                onClick={handleGoogleSignIn}
                style={{ marginTop: 4 }}
              >
                Continue with Google
              </button>
            )}
            {accountType === 'admin' && (
              <p className="demo-hint">
                Sign in with your configured administrator username or email (e.g. <strong>admin</strong>).
              </p>
            )}
          </>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div className="form-field">
              <label htmlFor="reset-email">Account email</label>
              <input id="reset-email" className="input" type="email" value={resetEmail} onChange={(e) => setResetEmail(e.target.value)} />
            </div>
            <button className="button button-secondary" type="button" onClick={handleRequestReset}>
              Request Reset Token
            </button>
            <div className="form-field">
              <label htmlFor="reset-token">Reset token</label>
              <input id="reset-token" className="input" value={resetToken} onChange={(e) => setResetToken(e.target.value)} />
            </div>
            <PasswordField id="reset-new-pw" label="New password" value={newPassword} autoComplete="new-password" onChange={setNewPassword} />
            <div style={{ display: 'flex', gap: 8 }}>
              <button className="button button-primary" type="button" onClick={handleConfirmReset} style={{ flex: 1 }}>
                Reset Password
              </button>
              <button className="button button-secondary" type="button" onClick={() => setShowReset(false)}>
                Back
              </button>
            </div>
          </div>
        )}
      </form>
    </AuthLayout>
  )
}
