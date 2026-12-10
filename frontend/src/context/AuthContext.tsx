import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { authService, AuthResponse } from '../services/auth';
import { getTokenExpiryMs, isTokenValid } from '../utils/jwt';

interface AuthContextType {
  user: AuthResponse | null;
  isAuthenticated: boolean;
  login: (username: string, pass: string) => Promise<void>;
  register: (username: string, email: string, pass: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthResponse | null>(() => authService.getCurrentUser());

  const logout = useCallback(() => {
    authService.logout();
    setUser(null);
  }, []);

  const syncAuthState = useCallback(() => {
    const saved = authService.getCurrentUser();
    if (!saved) {
      setUser(null);
    } else {
      setUser((prev) => (prev?.userId === saved.userId && prev?.token === saved.token ? prev : saved));
    }
  }, []);

  useEffect(() => {
    syncAuthState();

    const handleVisibilityOrFocus = () => {
      if (document.visibilityState === 'visible') {
        syncAuthState();
      }
    };

    const handleStorage = (e: StorageEvent) => {
      if (e.key === 'token' || e.key === 'user' || e.key === null) {
        syncAuthState();
      }
    };

    document.addEventListener('visibilitychange', handleVisibilityOrFocus);
    window.addEventListener('focus', syncAuthState);
    window.addEventListener('storage', handleStorage);

    return () => {
      document.removeEventListener('visibilitychange', handleVisibilityOrFocus);
      window.removeEventListener('focus', syncAuthState);
      window.removeEventListener('storage', handleStorage);
    };
  }, [syncAuthState]);

  useEffect(() => {
    if (!user?.token) return;

    if (!isTokenValid(user.token)) {
      logout();
      return;
    }

    const expiryMs = getTokenExpiryMs(user.token);
    if (!expiryMs) return;

    const remainingMs = expiryMs - Date.now();
    if (remainingMs <= 0) {
      logout();
      return;
    }

    // Cap timeout delay to max 32-bit signed integer (~24.8 days)
    const delay = Math.min(remainingMs, 2_147_483_647);
    const timer = window.setTimeout(() => {
      if (!isTokenValid()) {
        logout();
      }
    }, delay);

    return () => window.clearTimeout(timer);
  }, [user, logout]);

  const login = async (username: string, pass: string) => {
    const data = await authService.login(username, pass);
    setUser(data);
  };

  const register = async (username: string, email: string, pass: string) => {
    const data = await authService.register(username, email, pass);
    setUser(data);
  };

  const authenticated = !!user && isTokenValid(user.token);

  return (
    <AuthContext.Provider value={{ user: authenticated ? user : null, isAuthenticated: authenticated, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used within an AuthProvider');
  return context;
};
