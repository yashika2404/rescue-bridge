import React, { createContext, useContext, useEffect, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const stored = localStorage.getItem('rescue_bridge_user');
      return stored ? JSON.parse(stored) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => localStorage.getItem('rescue_bridge_token'));
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('rescue_bridge_token')));

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    api
      .get('/users/me')
      .then((res) => {
        if (res.data?.data) {
          setUser(res.data.data);
          localStorage.setItem('rescue_bridge_user', JSON.stringify(res.data.data));
        }
      })
      .catch(() => {
        localStorage.removeItem('rescue_bridge_token');
        localStorage.removeItem('rescue_bridge_user');
        setToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, [token]);

  const saveSession = (authData) => {
    localStorage.setItem('rescue_bridge_token', authData.token);
    localStorage.setItem('rescue_bridge_user', JSON.stringify(authData.user));
    setToken(authData.token);
    setUser(authData.user);
  };

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password });
    saveSession(res.data.data);
    return res.data.data;
  };

  const register = async (payload) => {
    const res = await api.post('/auth/register', payload);
    saveSession(res.data.data);
    return res.data.data;
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // ignore logout errors on expired token
    }
    localStorage.removeItem('rescue_bridge_token');
    localStorage.removeItem('rescue_bridge_user');
    setToken(null);
    setUser(null);
  };

  const refreshUser = async () => {
    const res = await api.get('/users/me');
    if (res.data?.data) {
      setUser(res.data.data);
      localStorage.setItem('rescue_bridge_user', JSON.stringify(res.data.data));
    }
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
