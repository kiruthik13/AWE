import React, { createContext, useState } from 'react';
import { AuthUser } from '../types';
import { STORAGE_KEYS } from '../constants';
import { authService } from '../services/authService';

export interface AuthContextValue {
  user: AuthUser | null;
  token: string | null;
  isAdmin: boolean;
  loginWithDevToken: (tenantCode: string, subjectRef: string) => Promise<void>;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(STORAGE_KEYS.token));
  const [user, setUser] = useState<AuthUser | null>(() => {
    const raw = localStorage.getItem(STORAGE_KEYS.user);
    return raw ? (JSON.parse(raw) as AuthUser) : null;
  });

  const loginWithDevToken = async (tenantCode: string, subjectRef: string) => {
    const data = await authService.loginWithDevToken(tenantCode, subjectRef);
    localStorage.setItem(STORAGE_KEYS.token, data.accessToken);
    localStorage.setItem(STORAGE_KEYS.user, JSON.stringify(data.user));
    setToken(data.accessToken);
    setUser(data.user);
  };

  const logout = () => {
    localStorage.removeItem(STORAGE_KEYS.token);
    localStorage.removeItem(STORAGE_KEYS.user);
    setToken(null);
    setUser(null);
  };

  const isAdmin = !!user?.roles?.some((r) => r.toUpperCase() === 'ADMIN');

  return (
    <AuthContext.Provider value={{ user, token, isAdmin, loginWithDevToken, logout }}>
      {children}
    </AuthContext.Provider>
  );
};
