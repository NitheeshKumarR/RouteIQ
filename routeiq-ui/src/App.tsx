import './App.css'
import { useEffect, useState } from 'react'
import { LoginPage } from './pages/auth/LoginPage'
import { SignupPage } from './pages/auth/SignupPage'
import { HomePage } from './pages/public/HomePage'
import { AdminDashboard } from './dispatch'
import { CustomerPortal } from './pages/customer/CustomerPortal'
import { DriverPortal } from './pages/driver/DriverPortal'
import { exchangeGoogleCode, fetchCurrentUser, logout } from './services/authApi'
import { clearAuthUser, loadAuthUser, saveAuthUser } from './services/apiClient'
import type { AccountType, User } from './types/user'

type Screen = 'home' | 'login' | 'signup' | 'portal'

function App() {
  const [screen, setScreen] = useState<Screen>(() => (loadAuthUser() ? 'portal' : 'home'))
  const [user, setUser] = useState<User | null>(() => loadAuthUser())
  const [accountType, setAccountType] = useState<AccountType>('user')
  const [oauthMessage, setOauthMessage] = useState('')

  // Handle Google OAuth callback (?code=...) and session refresh
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const code = params.get('code')
    if (window.location.pathname.includes('/oauth/google/callback') && code) {
      const redirectUri = `${window.location.origin}/oauth/google/callback`
      exchangeGoogleCode(code, redirectUri)
        .then((authenticated) => {
          setUser(authenticated)
          setScreen('portal')
          window.history.replaceState({}, document.title, '/')
        })
        .catch((err) => {
          setOauthMessage(err instanceof Error ? err.message : 'Google authentication failed.')
          setScreen('login')
          window.history.replaceState({}, document.title, '/')
        })
      return
    }

    const stored = loadAuthUser()
    if (stored?.token) {
      fetchCurrentUser()
        .then((fresh) => {
          const merged = { ...fresh, token: stored.token }
          saveAuthUser(merged)
          setUser(merged)
        })
        .catch(() => {
          clearAuthUser()
          setUser(null)
          setScreen('login')
        })
    }
  }, [])

  const handleLogout = () => {
    void logout()
    setUser(null)
    setScreen('login')
  }

  if (screen === 'home') {
    return (
      <HomePage
        onSignIn={() => setScreen('login')}
        onSignUp={() => setScreen('signup')}
      />
    )
  }

  if (screen === 'login') {
    return (
      <div>
        {oauthMessage && (
          <div style={{ padding: 12, background: '#FEF2F2', color: '#B91C1C', textAlign: 'center', fontSize: 13 }}>
            {oauthMessage}
          </div>
        )}
        <LoginPage
          accountType={accountType}
          onAccountTypeChange={setAccountType}
          onAuthenticated={(authenticatedUser) => {
            setOauthMessage('')
            setUser(authenticatedUser)
            setScreen('portal')
          }}
          onSignup={() => setScreen('signup')}
        />
      </div>
    )
  }

  if (screen === 'signup') {
    return (
      <SignupPage
        accountType={accountType === 'admin' ? 'user' : accountType}
        onAccountTypeChange={(nextAccountType) => {
          setAccountType(nextAccountType)
          if (nextAccountType === 'admin') setScreen('login')
        }}
        onSignupComplete={() => setScreen('login')}
        onLogin={() => setScreen('login')}
      />
    )
  }

  if (!user) {
    return (
      <LoginPage
        accountType={accountType}
        onAccountTypeChange={setAccountType}
        onAuthenticated={(authenticatedUser) => {
          setUser(authenticatedUser)
          setScreen('portal')
        }}
        onSignup={() => setScreen('signup')}
      />
    )
  }

  if (user.role === 'ADMIN') {
    return <AdminDashboard onLogout={handleLogout} />
  }

  if (user.role === 'DRIVER') {
    return (
      <DriverPortal
        user={user}
        onUserUpdated={setUser}
        onLogout={handleLogout}
      />
    )
  }

  return (
    <CustomerPortal
      user={user}
      onUserUpdated={setUser}
      onLogout={handleLogout}
    />
  )
}

export default App
