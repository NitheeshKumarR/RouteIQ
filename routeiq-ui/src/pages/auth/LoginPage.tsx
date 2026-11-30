import { useState } from 'react'
import { AuthLayout } from '../../components/auth/AuthLayout'
import { FormMessage } from '../../components/auth/FormMessage'
import { PasswordField } from '../../components/auth/PasswordField'
import { RoleTabs } from '../../components/auth/RoleTabs'
import { login } from '../../services/authApi'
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
  const [loading, setLoading] = useState(false)

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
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

  return (
    <AuthLayout
      title="Sign in to your account"
      subtitle={`Use your ${accountType} credentials to continue.`}
      alternateAction={accountType === 'admin'
        ? <>Admin access is provisioned by RouteIQ.</>
        : <>New here? <button className="text-button" type="button" onClick={onSignup}>Create an account</button></>}
    >
      <form className="auth-form" onSubmit={submit} noValidate>
        <RoleTabs activeRole={accountType} onChange={onAccountTypeChange} />
        {error && <FormMessage message={error} />}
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
        <button className="button button-primary auth-submit" type="submit" disabled={loading}>
          {loading ? 'Signing in...' : 'Sign in'}
        </button>
        {accountType === 'admin' && (
          <p className="demo-hint">
            Admin username/email: <strong>admin</strong> or <strong>admin@routeiq.com</strong>
            <br />
            Password: <strong>RouteIQAdmin!2026</strong>
          </p>
        )}
      </form>
    </AuthLayout>
  )
}
