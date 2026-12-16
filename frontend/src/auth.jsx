import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api } from './api';

// Remembers who is logged in, for every page of the app.
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);

  const refresh = useCallback(async () => {
    try {
      const data = await api('/auth/me');
      setUser(data.user);
    } catch {
      setUser(null);
    } finally {
      setReady(true);
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  const login = async (email, password) => {
    const u = await api('/auth/login', { method: 'POST', body: { email, password } });
    await refresh(); // gets a fresh CSRF cookie for the new session
    return u;
  };

  const logout = async () => {
    try { await api('/auth/logout', { method: 'POST' }); } catch { /* already logged out */ }
    setUser(null);
    await refresh();
  };

  return (
    <AuthContext.Provider value={{ user, ready, login, logout, refresh, setUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
