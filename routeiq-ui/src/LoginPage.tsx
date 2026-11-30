/* LoginPage.tsx – sign in / register screen */
import { useState, type FormEvent } from 'react';
import { useAuth } from './AuthContext';
import type { ApiError } from './api';

export default function LoginPage() {
  const { login, register, loading } = useAuth();
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [role, setRole] = useState('CUSTOMER');
  const [error, setError] = useState('');

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError('');
    try {
      if (mode === 'login') {
        await login(email, password);
      } else {
        await register(email, password, fullName, role);
      }
    } catch (err) {
      const ae = err as ApiError;
      setError(ae.message ?? 'Request failed. Please try again.');
    }
  }

  return (
    <div className="page-shell" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', minHeight: '100vh' }}>
      <div className="content-card" style={{ width: 420, padding: '36px 32px' }}>
        {/* Brand */}
        <div style={{ textAlign: 'center', marginBottom: 28 }}>
          <svg width="36" height="36" viewBox="0 0 24 26" fill="none" stroke="#1769e8" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12 3 22 8 12 13 2 8 12 3M2 8v11l10 5 10-5V8M12 13v11M7 5.5l10 5" />
          </svg>
          <div style={{ fontSize: 24, fontWeight: 750, letterSpacing: -1, marginTop: 8 }}>
            Route<span style={{ color: '#1769e8' }}>IQ</span>
          </div>
          <div style={{ fontSize: 11, color: '#7d8ba7', marginTop: 4 }}>Parcel & Customer Management</div>
        </div>

        {/* Tab toggle */}
        <div style={{ display: 'flex', borderBottom: '1px solid #e2e8f4', marginBottom: 24 }}>
          {(['login', 'register'] as const).map(m => (
            <button
              key={m}
              style={{
                flex: 1, border: 0, background: 'none', padding: '10px 0', fontSize: 13,
                fontWeight: 600, color: mode === m ? '#1769e8' : '#8795ae',
                borderBottom: mode === m ? '2px solid #1769e8' : '2px solid transparent',
              }}
              onClick={() => { setMode(m); setError(''); }}
            >
              {m === 'login' ? 'Sign In' : 'Create Account'}
            </button>
          ))}
        </div>

        <form onSubmit={handleSubmit}>
          {mode === 'register' && (
            <>
              <label style={labelStyle}>
                Full Name
                <input style={inputStyle} required value={fullName} onChange={e => setFullName(e.target.value)} placeholder="Manisha Devi" />
              </label>
              <label style={labelStyle}>
                Account Type
                <select style={inputStyle} value={role} onChange={e => setRole(e.target.value)}>
                  <option value="CUSTOMER">Customer</option>
                  <option value="DRIVER">Driver</option>
                  <option value="ADMIN">Admin</option>
                </select>
              </label>
            </>
          )}
          <label style={labelStyle}>
            Email
            <input style={inputStyle} type="email" required value={email}
              onChange={e => setEmail(e.target.value)} placeholder="you@example.com" />
          </label>
          <label style={labelStyle}>
            Password
            <input style={inputStyle} type="password" required value={password}
              onChange={e => setPassword(e.target.value)} placeholder="••••••••" />
          </label>

          {error && (
            <div style={{ background: '#ffeaed', border: '1px solid #f5b4bb', borderRadius: 8, padding: '10px 14px', fontSize: 12, color: '#b72b3d', marginBottom: 12 }}>
              {error}
            </div>
          )}

          <button
            className="button button-primary"
            style={{ width: '100%', marginTop: 8 }}
            disabled={loading}
          >
            {loading ? 'Please wait…' : mode === 'login' ? 'Sign In' : 'Create Account'}
          </button>
        </form>

        <p style={{ fontSize: 11, color: '#8795ae', textAlign: 'center', marginTop: 20 }}>
          {mode === 'login' ? "Don't have an account? " : 'Already have an account? '}
          <button style={{ border: 0, background: 'none', color: '#1769e8', fontWeight: 600, fontSize: 11 }}
            onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); }}>
            {mode === 'login' ? 'Register' : 'Sign In'}
          </button>
        </p>
      </div>
    </div>
  );
}

const labelStyle: React.CSSProperties = {
  display: 'flex', flexDirection: 'column', gap: 6,
  fontSize: 12, fontWeight: 550, marginBottom: 14,
};
const inputStyle: React.CSSProperties = {
  border: '1px solid #d9e2f1', borderRadius: 8, padding: '10px 12px',
  fontSize: 13, background: 'white', width: '100%',
};
