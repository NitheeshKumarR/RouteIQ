/* AuthContext.tsx
 *
 * Provides the logged-in user throughout the React component tree.
 * On first load it restores the session from localStorage so a page
 * refresh does not log the user out.
 *
 * Usage:
 *   const { user, login, logout, loading } = useAuth();
 */
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { authApi, type AuthResponseDto, type ApiError } from './api';

interface AuthUser {
  token: string;
  userId: number;
  email: string;
  fullName: string;
  role: string; // CUSTOMER | DRIVER | ADMIN
}

interface AuthContextValue {
  user: AuthUser | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, fullName: string, role?: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function restoreUser(): AuthUser | null {
  try {
    const raw = localStorage.getItem('routeiq-user');
    if (raw) return JSON.parse(raw) as AuthUser;
  } catch { /* ignore */ }
  return null;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(restoreUser);
  const [loading, setLoading] = useState(false);

  // Keep token in sync with user state
  useEffect(() => {
    if (user) {
      localStorage.setItem('routeiq-user', JSON.stringify(user));
      localStorage.setItem('routeiq-token', user.token);
    } else {
      localStorage.removeItem('routeiq-user');
      localStorage.removeItem('routeiq-token');
    }
  }, [user]);

  async function login(email: string, password: string) {
    setLoading(true);
    try {
      const res: AuthResponseDto = await authApi.login(email, password);
      setUser({ token: res.token, userId: res.userId, email: res.email, fullName: res.fullName, role: res.role });
    } finally {
      setLoading(false);
    }
  }

  async function register(email: string, password: string, fullName: string, role?: string) {
    setLoading(true);
    try {
      const res: AuthResponseDto = await authApi.register({ email, password, fullName, role });
      setUser({ token: res.token, userId: res.userId, email: res.email, fullName: res.fullName, role: res.role });
    } finally {
      setLoading(false);
    }
  }

  function logout() {
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
