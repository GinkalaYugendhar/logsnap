import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { api, session } from './api';
import type { AuthResponse, Employee, LoginRequest, SignupRequest } from '../types/api';

export interface AuthContextValue {
  user: Employee | null;
  loading: boolean;
  isAdmin: boolean;
  login: (email: string, password: string) => Promise<Employee>;
  signup: (payload: SignupRequest) => Promise<Employee>;
  logout: () => Promise<void>;
  setUser: (user: Employee | null) => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Employee | null>(null);
  const [loading, setLoading] = useState<boolean>(Boolean(session.get()?.accessToken));

  useEffect(() => {
    if (!session.get()?.accessToken) return undefined;
    let cancelled = false;
    api.get<Employee>('/api/auth/me')
      .then((me) => {
        if (!cancelled) setUser(me);
      })
      .catch(() => session.clear())
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    const onLogout = () => setUser(null);
    window.addEventListener('auth:logout', onLogout);
    return () => window.removeEventListener('auth:logout', onLogout);
  }, []);

  const accept = useCallback((auth: AuthResponse): Employee => {
    session.write(auth);
    setUser(auth.user);
    return auth.user;
  }, []);

  const login = useCallback(
    async (email: string, password: string) => {
      const body: LoginRequest = { email, password };
      return accept(await api.public.post<AuthResponse>('/api/auth/login', body));
    },
    [accept],
  );

  const signup = useCallback(
    async (payload: SignupRequest) => accept(await api.public.post<AuthResponse>('/api/auth/signup', payload)),
    [accept],
  );

  const logout = useCallback(async () => {
    const tokens = session.get();
    try {
      if (tokens?.refreshToken) await api.public.post('/api/auth/logout', { refreshToken: tokens.refreshToken });
    } catch {
      /* the token is discarded locally either way */
    }
    session.clear();
    setUser(null);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ user, loading, isAdmin: user?.role === 'ADMIN', login, signup, logout, setUser }),
    [user, loading, login, signup, logout],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}

/** The signed-in user. Only call this beneath a route that already requires authentication. */
export function useCurrentUser(): Employee {
  const { user } = useAuth();
  if (!user) throw new Error('No signed-in user');
  return user;
}
