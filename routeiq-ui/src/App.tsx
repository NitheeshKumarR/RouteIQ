import './App.css'
import { useState } from 'react'
import { LoginPage } from './pages/auth/LoginPage'
import { SignupPage } from './pages/auth/SignupPage'
import { UserManagementPage } from './pages/admin/UserManagementPage'
import { ProfilePage } from './pages/user/ProfilePage'
import { SettingsPage } from './pages/user/SettingsPage'
import { HomePage } from './pages/public/HomePage'
import { AdminDashboard } from './dispatch'
import { logout } from './services/authApi'
import type { AccountType, User } from './types/user'

type Screen = 'home' | 'login' | 'signup' | 'profile' | 'settings' | 'admin'

function App() {
  const [screen, setScreen] = useState<Screen>('home')
  const [user, setUser] = useState<User | null>(null)
  const [accountType, setAccountType] = useState<AccountType>('user')

  if (screen === 'home') {
    return <HomePage
      onSignIn={() => setScreen('login')}
      onSignUp={() => setScreen('signup')}
    />
  }

  if (screen === 'login') {
    return <LoginPage
      accountType={accountType}
      onAccountTypeChange={setAccountType}
      onAuthenticated={(authenticatedUser) => {
        setUser(authenticatedUser)
        setScreen(authenticatedUser.role === 'ADMIN' ? 'admin' : 'profile')
      }}
      onSignup={() => setScreen('signup')}
    />
  }
  if (screen === 'signup') {
    return <SignupPage
      accountType={accountType === 'admin' ? 'user' : accountType}
      onAccountTypeChange={(nextAccountType) => {
        setAccountType(nextAccountType)
        if (nextAccountType === 'admin') setScreen('login')
      }}
      onSignupComplete={() => setScreen('login')}
      onLogin={() => setScreen('login')}
    />
  }
  if (!user) {
    setScreen('login')
    return null
  }

  if (user.role === 'ADMIN' && screen === 'admin') {
    return (
      <AdminDashboard
        onLogout={() => {
          void logout()
          setUser(null)
          setAccountType('admin')
          setScreen('login')
        }}
      />
    )
  }

  return (
    <main className="dashboard-shell page-shell">
      <aside className="dashboard-sidebar app-sidebar">
        <div className="sidebar-brand"><span className="brand-mark brand-mark-small">R</span><span className="brand-wordmark">Route<span>IQ</span></span></div>
        <nav className="sidebar-nav" aria-label="Account navigation">
          <button className={screen === 'profile' ? 'nav-item active' : 'nav-item'} type="button" onClick={() => setScreen('profile')}>Profile</button>
          <button className={screen === 'settings' ? 'nav-item active' : 'nav-item'} type="button" onClick={() => setScreen('settings')}>Settings</button>
          {user.role === 'ADMIN' && <button className={screen === 'admin' ? 'nav-item active' : 'nav-item'} type="button" onClick={() => setScreen('admin')}>User management</button>}
        </nav>
        <button className="nav-item sidebar-signout" type="button" onClick={() => { setUser(null); setScreen('home') }}>Sign out</button>
      </aside>
      {screen === 'profile' && <ProfilePage user={user} onNavigate={setScreen} />}
      {screen === 'settings' && <SettingsPage onBack={() => setScreen('profile')} />}
      {screen === 'admin' && user.role === 'ADMIN' && <UserManagementPage currentUser={user} />}
    </main>
  )
}

export default App
